package `in`.bluetext.dualcalculator

import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.populateLibraryOrFavTab(body: LinearLayout, filtered: List<GameDef>, favs: Set<String>) {
    if (currentTab == 1) {
        val field = EditText(this).apply {
            hint = "Search games"
            setHintTextColor(T.Muted)
            setTextColor(T.Ink)
            typeface = T.medium
            textSize = 16f
            setSingleLine()
            setText(searchQuery)
            setPadding(dp(16),0,dp(16),0)
            val glass = ConsoleIcon.drawable(Glyph.SEARCH,T.Muted)
            glass.setBounds(0,0,dp(20),dp(20))
            setCompoundDrawablesRelative(glass,null,null,null)
            compoundDrawablePadding = dp(10)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = T.surface(context)
            setOnEditorActionListener { _, _, _ ->
                context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(windowToken,0)
                searchQuery = text.toString().trim()
                showHub()
                true
            }
        }
        body.addView(field,LayoutParams(-1,dp(52)).apply { setMargins(dp(16),dp(4),dp(16),dp(8)) })
        body.addView(buildCategoryRow())
    } else body.addView(section("Saved games"))
    if (filtered.isEmpty()) {
        val message = if (currentTab == 2) "Bookmark a cover to save it here" else "No matches. Try another title."
        body.addView(gameText(message,15,T.Muted).apply { gravity = Gravity.CENTER },-1,dp(90))
        if (currentTab == 1) body.addView(ConsoleButton(this,"Clear filters") {
            searchQuery = ""; selectedCategory = "All"; showHub()
        },LayoutParams(-1,dp(48)).apply { setMargins(dp(16),0,dp(16),0) })
        return
    }
    val width = resources.displayMetrics.widthPixels
    val cols = (width / dp(176)).coerceIn(2,6)
    val w = (width - dp(32) - dp(14)*(cols-1))/cols
    for (group in filtered.chunked(cols)) {
        val row = LinearLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(dp(16),dp(8),0,dp(8))
        }
        for (g in group) row.addView(poster(g,g.id in favs,w),LayoutParams(w,-2).apply { marginEnd = dp(14) })
        body.addView(row)
    }
}
