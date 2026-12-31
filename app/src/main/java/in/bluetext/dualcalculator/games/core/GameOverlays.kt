package `in`.bluetext.dualcalculator.games.core

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

data class HowToStep(val icon: String, val text: String)

data class EndSummary(
    val title: String,
    val scoreLabel: String,
    val score: Int,
    val bestScore: Int,
    val isNewBest: Boolean,
    val stars: Int = 0,
    val coinsEarned: Int = 0,
    val xpEarned: Int = 0,
    val hasNextLevel: Boolean = false,
    val rewardedLabel: String? = null
)

object GameOverlays {

    fun createStartCard(
        ctx: Context, title: String, icon: String, bestScore: Int,
        levels: List<LevelDef> = emptyList(), selectedLevelId: Int = 1,
        selectedDifficulty: GameDifficulty = GameDifficulty.NORMAL,
        howToSteps: List<HowToStep> = emptyList(), onSelectLevel: (Int) -> Unit = {},
        onSelectDifficulty: (GameDifficulty) -> Unit = {}, showDifficulty: Boolean = levels.isEmpty(),
        onStart: () -> Unit
    ): View {
        val root = GameOverlayTheme.backdrop(ctx)
        val card = GameOverlayTheme.cardBox(ctx)
        val dp = { v: Int -> GameOverlayTheme.dp(ctx, v) }

        card.addView(TextView(ctx).apply { text = icon; textSize = 44f; gravity = Gravity.CENTER })
        card.addView(TextView(ctx).apply {
            text = title; textSize = 22f; setTypeface(null, Typeface.BOLD)
            setTextColor(GameOverlayTheme.ON_SURFACE); gravity = Gravity.CENTER
        })
        card.addView(TextView(ctx).apply {
            text = "BEST  $bestScore"; textSize = 12f; letterSpacing = 0.08f
            setTypeface(null, Typeface.BOLD); setTextColor(GameOverlayTheme.PRIMARY)
            setPadding(0, dp(2), 0, dp(10))
        })

        if (levels.isNotEmpty()) {
            var cur = selectedLevelId
            val lvlRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val label = TextView(ctx).apply {
                val lv = levels.firstOrNull { it.id == cur } ?: levels.first()
                text = "LVL ${lv.id} · ${lv.name}"; textSize = 13f
                setTypeface(null, Typeface.BOLD); setTextColor(GameOverlayTheme.ON_SURFACE)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            lvlRow.addView(GameOverlayTheme.rowButton(ctx, "◀", false, 0.25f) {
                cur = if (cur <= levels.first().id) levels.last().id else cur - 1
                val lv = levels.firstOrNull { it.id == cur } ?: levels.first()
                label.text = "LVL ${lv.id} · ${lv.name}"; onSelectLevel(cur)
            })
            lvlRow.addView(label)
            lvlRow.addView(GameOverlayTheme.rowButton(ctx, "▶", false, 0.25f) {
                cur = if (cur >= levels.last().id) levels.first().id else cur + 1
                val lv = levels.firstOrNull { it.id == cur } ?: levels.first()
                label.text = "LVL ${lv.id} · ${lv.name}"; onSelectLevel(cur)
            })
            card.addView(lvlRow)
        }
        if (showDifficulty) {
            var curDiff = selectedDifficulty
            val diffRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = dp(4) }
            }
            val btns = mutableListOf<TextView>()
            GameDifficulty.entries.forEachIndexed { idx, d ->
                val b = GameOverlayTheme.rowButton(ctx, d.name.lowercase().replaceFirstChar { it.uppercase() }, d == curDiff, 1f, if (idx < 2) 6 else 0) {
                    curDiff = d; onSelectDifficulty(d)
                    btns.forEachIndexed { bi, tv ->
                        val active = GameDifficulty.entries[bi] == curDiff
                        tv.setTextColor(if (active) Color.WHITE else GameOverlayTheme.ON_SURFACE)
                        tv.background = GameOverlayTheme.rounded(
                            if (active) GameOverlayTheme.PRIMARY else GameOverlayTheme.CARD,
                            dp(24).toFloat(), if (active) 0 else GameOverlayTheme.STROKE, if (active) 0 else dp(1)
                        )
                    }
                }
                btns.add(b); diffRow.addView(b)
            }
            card.addView(diffRow)
        }

        howToSteps.take(3).forEach { step -> card.addView(GameOverlayTheme.howToRow(ctx, step.icon, step.text)) }
        card.addView(GameOverlayTheme.pillButton(ctx, "▶  START GAME", true, onClick = onStart))
        root.addView(card)
        return root
    }

    fun createPauseCard(
        ctx: Context,
        onResume: () -> Unit,
        onRestart: () -> Unit,
        onSettings: () -> Unit,
        onExit: () -> Unit
    ): View {
        val root = GameOverlayTheme.backdrop(ctx)
        val card = GameOverlayTheme.cardBox(ctx)
        card.addView(TextView(ctx).apply {
            text = "PAUSED"; textSize = 22f; letterSpacing = 0.10f
            setTypeface(null, Typeface.BOLD); setTextColor(GameOverlayTheme.ON_SURFACE)
            setPadding(0, 0, 0, GameOverlayTheme.dp(ctx, 8))
        })
        card.addView(GameOverlayTheme.pillButton(ctx, "▶  Resume", true, onClick = onResume))
        card.addView(GameOverlayTheme.pillButton(ctx, "↻  Restart", false, onClick = onRestart))
        card.addView(GameOverlayTheme.pillButton(ctx, "⚙  Settings", false, onClick = onSettings))
        card.addView(GameOverlayTheme.pillButton(ctx, "←  Exit to Hub", false, onClick = onExit))
        root.addView(card)
        return root
    }

    fun createEndCard(
        ctx: Context,
        summary: EndSummary,
        onRetry: () -> Unit,
        onNextLevel: (() -> Unit)? = null,
        onHome: () -> Unit,
        onRewarded: (() -> Unit)? = null,
        ads: GameAdsPort? = null,
        onDoubleCoinsEarned: ((Int) -> Unit)? = null
    ): View {
        val root = GameOverlayTheme.backdrop(ctx)
        val card = GameOverlayTheme.cardBox(ctx)
        val dp = { v: Int -> GameOverlayTheme.dp(ctx, v) }

        card.addView(TextView(ctx).apply {
            text = summary.title; textSize = 22f; setTypeface(null, Typeface.BOLD)
            setTextColor(GameOverlayTheme.ON_SURFACE); gravity = Gravity.CENTER
        })
        if (summary.isNewBest) card.addView(TextView(ctx).apply {
            text = "★ NEW BEST! ★"; textSize = 12f; setTypeface(null, Typeface.BOLD)
            setTextColor(GameOverlayTheme.GOLD); setPadding(0, dp(2), 0, dp(2))
        })
        val starStr = buildString {
            repeat(summary.stars.coerceIn(0, 3)) { append("★ ") }
            repeat((3 - summary.stars.coerceIn(0, 3))) { append("☆ ") }
        }.trim()
        card.addView(TextView(ctx).apply {
            text = starStr; textSize = 26f; setTextColor(GameOverlayTheme.GOLD)
            setPadding(0, dp(4), 0, dp(4))
        })
        val scoreTv = TextView(ctx).apply {
            text = "${summary.scoreLabel}: 0"; textSize = 20f
            setTypeface(null, Typeface.BOLD); setTextColor(GameOverlayTheme.PRIMARY)
        }
        val rewardTv = TextView(ctx).apply {
            text = "+0 XP   ·   +0 🪙"; textSize = 13f
            setTextColor(GameOverlayTheme.SECONDARY); setPadding(0, dp(2), 0, dp(10))
        }
        card.addView(scoreTv); card.addView(rewardTv)
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650L
            addUpdateListener { anim ->
                val f = GameEasing.easeInOutCubic(anim.animatedValue as Float)
                scoreTv.text = "${summary.scoreLabel}: ${(summary.score * f).toInt()}"
                rewardTv.text = "+${(summary.coinsEarned * f).toInt()} 🪙   ·   +${(summary.xpEarned * f).toInt()} XP"
            }
            start()
        }
        if (summary.hasNextLevel && onNextLevel != null) {
            card.addView(GameOverlayTheme.pillButton(ctx, "Next Level  →", true, onClick = onNextLevel))
        }
        if (summary.rewardedLabel != null && onRewarded != null) {
            card.addView(GameOverlayTheme.pillButton(ctx, "🎬  ${summary.rewardedLabel}", true, GameOverlayTheme.SECONDARY, Color.WHITE, onRewarded))
        }
        GameOverlayTheme.doubleCoinsButton(ctx, summary.coinsEarned, ads, rewardTv, summary.xpEarned, onDoubleCoinsEarned)?.let { card.addView(it) }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) }
        }
        row.addView(GameOverlayTheme.rowButton(ctx, "↻ Retry", !summary.hasNextLevel, 1f, 8, onRetry))
        row.addView(GameOverlayTheme.rowButton(ctx, "Home", false, 1f, 0, onHome))
        card.addView(row)
        root.addView(card)
        return root
    }
}
