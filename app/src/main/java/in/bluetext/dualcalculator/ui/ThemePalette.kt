package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

data class AccentColors(
    val id: String,
    val label: String,
    val primary: Int,
    val onPrimary: Int,
    val softBg: Int,
    val softText: Int
)

object ThemePalette {

    fun isDark(ctx: Context): Boolean {
        val mode = ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    fun options(ctx: Context): List<AccentColors> {
        val dark = isDark(ctx)
        return listOf(
            AccentColors(
                id = "teal",
                label = "Teal",
                primary = Color.parseColor(if (dark) "#80D5CB" else "#005C55"),
                onPrimary = Color.parseColor(if (dark) "#003733" else "#FFFFFF"),
                softBg = Color.parseColor(if (dark) "#00504A" else "#D6F5F0"),
                softText = Color.parseColor(if (dark) "#B2FFF5" else "#003733")
            ),
            AccentColors(
                id = "indigo",
                label = "Indigo",
                primary = Color.parseColor(if (dark) "#A5B4FC" else "#3730A3"),
                onPrimary = Color.parseColor(if (dark) "#1E1B4B" else "#FFFFFF"),
                softBg = Color.parseColor(if (dark) "#312E81" else "#E0E7FF"),
                softText = Color.parseColor(if (dark) "#E0E7FF" else "#1E1B4B")
            ),
            AccentColors(
                id = "emerald",
                label = "Emerald",
                primary = Color.parseColor(if (dark) "#6EE7B7" else "#047857"),
                onPrimary = Color.parseColor(if (dark) "#022C22" else "#FFFFFF"),
                softBg = Color.parseColor(if (dark) "#064E3B" else "#D1FAE5"),
                softText = Color.parseColor(if (dark) "#D1FAE5" else "#022C22")
            ),
            AccentColors(
                id = "amber",
                label = "Amber",
                primary = Color.parseColor(if (dark) "#FCD34D" else "#B45309"),
                onPrimary = Color.parseColor(if (dark) "#451A03" else "#FFFFFF"),
                softBg = Color.parseColor(if (dark) "#78350F" else "#FEF3C7"),
                softText = Color.parseColor(if (dark) "#FEF3C7" else "#451A03")
            ),
            AccentColors(
                id = "slate",
                label = "Slate",
                primary = Color.parseColor(if (dark) "#CBD5E1" else "#334155"),
                onPrimary = Color.parseColor(if (dark) "#0F172A" else "#FFFFFF"),
                softBg = Color.parseColor(if (dark) "#1E293B" else "#E2E8F0"),
                softText = Color.parseColor(if (dark) "#F1F5F9" else "#0F172A")
            )
        )
    }

    fun get(ctx: Context, id: String): AccentColors {
        val list = options(ctx)
        return list.firstOrNull { it.id == id } ?: list.first()
    }
}
