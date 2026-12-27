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
                label = "Default",
                primary = Color.parseColor(if (dark) "#80D5CB" else "#005C55"),
                onPrimary = Color.parseColor(if (dark) "#003733" else "#FFFFFF"),
                softBg = Color.parseColor(if (dark) "#00504A" else "#D6F5F0"),
                softText = Color.parseColor(if (dark) "#B2FFF5" else "#003733")
            )
        )
    }

    fun get(ctx: Context, @Suppress("UNUSED_PARAMETER") id: String): AccentColors {
        return options(ctx).first()
    }
}
