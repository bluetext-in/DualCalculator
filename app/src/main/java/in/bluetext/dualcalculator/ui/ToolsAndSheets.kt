package `in`.bluetext.dualcalculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import `in`.bluetext.dualcalculator.R
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.data.CalculatorStorage
import `in`.bluetext.dualcalculator.model.AppState
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

enum class ToolCategory { FINANCE, CONVERTER }

enum class ToolKind(val emoji: String, val title: String, val subtitle: String, val category: ToolCategory) {
    GST("🧾", "GST, Tax & Margin", "Add/remove GST & retail markup", ToolCategory.FINANCE),
    EMI("🏦", "Loan & EMI", "Monthly EMI & total interest", ToolCategory.FINANCE),
    MORTGAGE("🏠", "Mortgage", "Down payment & amortization", ToolCategory.FINANCE),
    INTEREST("📈", "Simple & Compound Interest", "Principal, rate & tenure", ToolCategory.FINANCE),
    DISCOUNT("🏷️", "Discount & Percentage", "Final price & savings", ToolCategory.FINANCE),
    CURRENCY("💱", "Currency Converter", "INR, USD, EUR, GBP, AED", ToolCategory.CONVERTER),
    UNIT("📏", "Unit Converter", "Weight, length, volume & area", ToolCategory.CONVERTER),
    DATE_AGE("📅", "Date & Age", "Days between dates", ToolCategory.CONVERTER),
    TIP("🍽️", "Tip & Bill Splitter", "Split totals per person", ToolCategory.CONVERTER),
    PROFIT_MARGIN("💰", "Profit & Margin", "Cost vs selling price & markup", ToolCategory.FINANCE),
    UNIT_PRICE("🛒", "Unit Price", "Compare price per kg/L/piece", ToolCategory.FINANCE),
    SALARY("💼", "Salary & Hourly Pay", "Daily/monthly pay calculator", ToolCategory.FINANCE),
    FUEL_COST("⛽", "Fuel Cost", "Trip distance, mileage & cost", ToolCategory.CONVERTER),
    BMI("⚖️", "BMI Calculator", "Body Mass Index & category", ToolCategory.CONVERTER),
    SIP("📊", "SIP Calculator", "Monthly mutual fund future value", ToolCategory.FINANCE),
    ROI("💹", "ROI Calculator", "Return on investment %", ToolCategory.FINANCE),
    INFLATION("🎈", "Inflation Calculator", "Future purchasing power", ToolCategory.FINANCE),
    CREDIT_CARD("💳", "Credit Card Payoff", "Months to pay off balance", ToolCategory.FINANCE),
    BMR_TDEE("🔥", "BMR & TDEE", "Daily resting & active calories", ToolCategory.CONVERTER),
    ELECTRICITY("⚡", "Electricity Bill", "Watts, hours & tariff cost", ToolCategory.CONVERTER),
    QUADRATIC("📐", "Quadratic Solver", "Solve ax² + bx + c = 0", ToolCategory.CONVERTER),
    ASPECT_RATIO("🖥️", "Aspect Ratio", "Simplify width × height ratio", ToolCategory.CONVERTER)
}

object ToolsAndSheets {

    private fun dp(ctx: Context, value: Int): Int =
        (value * ctx.resources.displayMetrics.density).toInt()

    private fun cardBox(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_pane_inactive)
        val p = dp(ctx, 12)
        setPadding(p, p, p, p)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(ctx, 10) }
    }

    private fun sectionLabel(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        setPadding(0, dp(ctx, 4), 0, dp(ctx, 6))
    }

    // --- 1. Variables & Inventory Dialog ---

    fun showHistoryDialog(ctx: Context, state: AppState, onHistoryChanged: () -> Unit = {}) {
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), dp(ctx, 8))
        }

        val tvStatCombined = TextView(ctx)
        val tvStatSessions = TextView(ctx)
        val tvStatRows = TextView(ctx)

        fun updateSummaryStats(): String {
            var totalRows = 0
            var combinedSum = BigDecimal.ZERO
            for (s in state.sessions) {
                totalRows += s.rows.size
                for (r in s.rows) {
                    r.result.toBigDecimalOrNull()?.let { combinedSum = combinedSum.add(it) }
                }
            }
            val combinedStr = ExpressionEvaluator.formatDecimal(combinedSum)
            tvStatCombined.text = combinedStr
            tvStatSessions.text = state.sessions.size.toString()
            tvStatRows.text = totalRows.toString()
            return combinedStr
        }

        // Summary Row
        val summaryRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(ctx, 10) }
        }
        fun statCard(label: String, valueView: TextView): LinearLayout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_scallop_badge)
            setPadding(dp(ctx, 10), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(ctx, 6)
            }
            addView(TextView(ctx).apply {
                text = label
                textSize = 11f
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            })
            valueView.apply {
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            }
            addView(valueView)
        }
        summaryRow.addView(statCard("Combined Σ", tvStatCombined))
        summaryRow.addView(statCard("Sessions", tvStatSessions))
        summaryRow.addView(statCard("Rows", tvStatRows))
        root.addView(summaryRow)

        var selectedSessionId: String? = null
        val filterScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val filterRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        filterScroll.addView(filterRow)
        root.addView(filterScroll)

        val listScroll = ScrollView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(ctx, 300)
            ).apply { topMargin = dp(ctx, 8) }
        }
        val listContainer = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        listScroll.addView(listContainer)
        root.addView(listScroll)

        val selectedRows = mutableSetOf<Pair<String, Int>>()

        fun renderFiltered() {
            updateSummaryStats()
            filterRow.removeAllViews()
            val items = listOf<Pair<String?, String>>(null to "All Sessions") + state.sessions.map { it.id to it.name }
            for ((sid, label) in items) {
                val active = sid == selectedSessionId
                filterRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = label
                    textSize = 12f
                    insetTop = 0
                    insetBottom = 0
                    minWidth = 0
                    setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(ctx, 32)
                    ).apply { marginEnd = dp(ctx, 6) }
                    if (active) {
                        setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_primary))
                        setTextColor(ContextCompat.getColor(ctx, R.color.brand_on_primary))
                    }
                    setOnClickListener {
                        selectedSessionId = sid
                        selectedRows.clear()
                        renderFiltered()
                    }
                })
            }

            listContainer.removeAllViews()
            val sessionsToShow = if (selectedSessionId == null) {
                state.sessions
            } else {
                state.sessions.filter { it.id == selectedSessionId }
            }
            var shownAny = false
            for (s in sessionsToShow) {
                if (s.rows.isEmpty()) continue
                shownAny = true
                var sSum = BigDecimal.ZERO
                s.rows.forEach { it.result.toBigDecimalOrNull()?.let { v -> sSum = sSum.add(v) } }
                val card = cardBox(ctx)
                val hdr = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                hdr.addView(TextView(ctx).apply {
                    text = s.name
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                })
                hdr.addView(TextView(ctx).apply {
                    text = "Σ ${ExpressionEvaluator.formatDecimal(sSum)}"
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                })
                card.addView(hdr)

                for ((idx, r) in s.rows.withIndex()) {
                    val key = s.id to idx
                    val line = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, dp(ctx, 4), 0, dp(ctx, 2))
                    }
                    val cb = CheckBox(ctx).apply {
                        isChecked = key in selectedRows
                        setOnCheckedChangeListener { _, checked ->
                            if (checked) selectedRows.add(key) else selectedRows.remove(key)
                        }
                    }
                    line.addView(cb)

                    val textCol = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    textCol.addView(TextView(ctx).apply {
                        text = r.expression
                        textSize = 13f
                        typeface = Typeface.MONOSPACE
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                    })
                    textCol.addView(TextView(ctx).apply {
                        text = "= ${r.result}"
                        textSize = 14f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    })
                    line.addView(textCol)

                    // Edit button
                    line.addView(TextView(ctx).apply {
                        text = "✎"
                        contentDescription = "Edit row"
                        isFocusable = true
                        isClickable = true
                        textSize = 15f
                        setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary))
                        setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6))
                        setOnClickListener {
                            val et = EditText(ctx).apply { setText(r.expression) }
                            AlertDialog.Builder(ctx)
                                .setTitle("Edit Row")
                                .setView(et)
                                .setPositiveButton("Save") { _, _ ->
                                    val newExpr = et.text.toString().trim()
                                    val numVars = state.variables.mapNotNull { (k, v) ->
                                        v.toBigDecimalOrNull()?.let { k to it }
                                    }.toMap()
                                    val eval = ExpressionEvaluator.evaluate(newExpr, numVars)
                                    if (eval is ExpressionEvaluator.EvalResult.Success) {
                                        s.rows[idx] = `in`.bluetext.dualcalculator.model.CalculationRow(newExpr, eval.formatted)
                                        onHistoryChanged()
                                        renderFiltered()
                                    } else {
                                        Toast.makeText(ctx, "Invalid expression", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .setNegativeButton("Cancel", null)
                                .show()
                        }
                    })

                    // Delete single row button
                    line.addView(TextView(ctx).apply {
                        text = "✕"
                        contentDescription = "Delete row"
                        isFocusable = true
                        isClickable = true
                        textSize = 14f
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_error))
                        setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 6), dp(ctx, 6))
                        setOnClickListener {
                            s.rows.removeAt(idx)
                            selectedRows.clear()
                            onHistoryChanged()
                            renderFiltered()
                        }
                    })

                    card.addView(line)
                }
                listContainer.addView(card)
            }
            if (!shownAny) {
                listContainer.addView(TextView(ctx).apply {
                    text = "No calculation rows yet. Press = in any session to record rows."
                    textSize = 13f
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                    setPadding(0, dp(ctx, 20), 0, dp(ctx, 20))
                    gravity = Gravity.CENTER
                })
            }
        }
        renderFiltered()

        fun csvEscape(s: String): String = "\"${s.replace("\"", "\"\"")}\""

        fun buildExportText(csv: Boolean): String {
            val useSelected = selectedRows.isNotEmpty()
            val combinedStr = updateSummaryStats()
            val sb = StringBuilder()
            if (csv) {
                sb.appendLine("Session,Expression,Result")
                for (s in state.sessions) {
                    for ((idx, r) in s.rows.withIndex()) {
                        if (!useSelected || (s.id to idx) in selectedRows) {
                            sb.appendLine("${csvEscape(s.name)},${csvEscape(r.expression)},${csvEscape(r.result)}")
                        }
                    }
                }
            } else {
                sb.appendLine("DualCalculator Receipt (Combined Σ = $combinedStr)")
                for (s in state.sessions) {
                    val matching = s.rows.withIndex().filter { (idx, _) -> !useSelected || (s.id to idx) in selectedRows }
                    if (matching.isEmpty()) continue
                    sb.appendLine("\n[${s.name}]")
                    for ((_, r) in matching) {
                        sb.appendLine("  ${r.expression} = ${r.result}")
                    }
                }
            }
            return sb.toString()
        }

        val sheet = BottomSheetDialog(ctx)
        val sheetWrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(ctx, 10), 0, dp(ctx, 16))
        }
        sheetWrap.addView(View(ctx).apply {
            setBackgroundResource(R.drawable.bg_pane_inactive)
            layoutParams = LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(ctx, 8)
            }
        })
        sheetWrap.addView(TextView(ctx).apply {
            text = "History & Export"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            setPadding(dp(ctx, 16), 0, dp(ctx, 16), dp(ctx, 6))
        })
        sheetWrap.addView(root)

        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), 0)
        }
        btnRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Delete Sel"
            textSize = 12f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_error))
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 48), 1f).apply { marginEnd = dp(ctx, 6) }
            setOnClickListener {
                if (selectedRows.isEmpty()) {
                    Toast.makeText(ctx, "Select rows to delete", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                for (s in state.sessions) {
                    val toRemove = selectedRows.filter { it.first == s.id }.map { it.second }.sortedDescending()
                    for (idx in toRemove) {
                        if (idx in s.rows.indices) s.rows.removeAt(idx)
                    }
                }
                selectedRows.clear()
                onHistoryChanged()
                renderFiltered()
            }
        })
        btnRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Export CSV"
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 48), 1f).apply { marginEnd = dp(ctx, 6) }
            setOnClickListener {
                val csv = buildExportText(csv = true)
                val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("DualCalculator CSV", csv))
                Toast.makeText(ctx, "CSV copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        })
        btnRow.addView(MaterialButton(ctx).apply {
            text = "Share"
            textSize = 12f
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_primary))
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_on_primary))
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 48), 1f)
            setOnClickListener {
                val text = buildExportText(csv = false)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                ctx.startActivity(Intent.createChooser(sendIntent, "Share Receipt"))
            }
        })
        sheetWrap.addView(btnRow)
        sheet.setContentView(sheetWrap)
        sheet.show()
    }

    // --- 3. Settings & Accessibility Dialog ---

    fun showSettingsDialog(
        ctx: Context,
        state: AppState,
        onSettingsUpdated: () -> Unit
    ) {
        val root = ScrollView(ctx)
        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), dp(ctx, 8))
        }

        val accCard = cardBox(ctx)
        accCard.addView(sectionLabel(ctx, "ACCESSIBILITY & ERGONOMICS"))

        fun addToggle(title: String, subtitle: String, initial: Boolean, onChange: (Boolean) -> Unit) {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(ctx, 4), 0, dp(ctx, 4))
            }
            val labels = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            labels.addView(TextView(ctx).apply {
                text = title
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            })
            labels.addView(TextView(ctx).apply {
                text = subtitle
                textSize = 12f
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            })
            val sw = MaterialSwitch(ctx).apply {
                isChecked = initial
                setOnCheckedChangeListener { _, checked -> onChange(checked) }
            }
            row.addView(labels)
            row.addView(sw)
            accCard.addView(row)
        }

        addToggle("Extra-Large Keypad", "Taller ergonomic keys for rapid entry", state.settings.largeKeypad) {
            state.settings.largeKeypad = it
            onSettingsUpdated()
        }
        addToggle("High-Contrast Focus Rings", "Visible outline for keyboard, mouse & joystick", state.settings.highContrastFocus) {
            state.settings.highContrastFocus = it
            onSettingsUpdated()
        }
        addToggle("Tactile Feedback", "Subtle haptic vibration on key press", state.settings.hapticFeedback) {
            state.settings.hapticFeedback = it
            onSettingsUpdated()
        }
        addToggle("Key Click Sounds", "Subtle click sound on key press", state.settings.soundFeedback) {
            state.settings.soundFeedback = it
            onSettingsUpdated()
        }
        body.addView(accCard)

        val controlsCard = cardBox(ctx)
        controlsCard.addView(sectionLabel(ctx, "KEYBOARD & JOYSTICK CONTROLS"))
        val shortcuts = listOf(
            "Swipe Pane" to "Switch Session",
            "Switch Pane" to "L1 / R1 or Alt/Ctrl+◀/▶",
            "Store Var" to "Ctrl + S",
            "Clear Rows" to "Ctrl + L",
            "Evaluate" to "Enter / Gamepad A or X",
            "New Session" to "Ctrl + N"
        )
        for ((k, v) in shortcuts) {
            val r = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(ctx, 2), 0, dp(ctx, 2))
            }
            r.addView(TextView(ctx).apply {
                text = k
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            r.addView(TextView(ctx).apply {
                text = v
                textSize = 13f
                typeface = Typeface.MONOSPACE
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            })
            controlsCard.addView(r)
        }
        body.addView(controlsCard)

        val appearanceCard = cardBox(ctx)
        appearanceCard.addView(sectionLabel(ctx, "APPEARANCE & THEME COLOR"))
        val themeRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(ctx, 8) }
        }
        lateinit var settingsDialog: AlertDialog
        val activeAccent = ThemePalette.get(ctx, state.settings.accentTheme)
        for ((mode, label) in listOf("light" to "Light", "dark" to "Dark", "system" to "System")) {
            val selected = state.settings.themeMode == mode
            themeRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = label
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 36), 1f).apply { marginEnd = dp(ctx, 4) }
                if (selected) {
                    setBackgroundColor(activeAccent.primary)
                    setTextColor(activeAccent.onPrimary)
                }
                setOnClickListener {
                    state.settings.themeMode = mode
                    onSettingsUpdated()
                    settingsDialog.dismiss()
                    AppCompatDelegate.setDefaultNightMode(
                        when (mode) {
                            "light" -> AppCompatDelegate.MODE_NIGHT_NO
                            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                        }
                    )
                }
            })
        }
        appearanceCard.addView(themeRow)

        val accentScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(ctx, 8) }
        }
        val accentRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        fun renderAccents() {
            accentRow.removeAllViews()
            for (opt in ThemePalette.options(ctx)) {
                val selected = state.settings.accentTheme == opt.id
                accentRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = opt.label
                    textSize = 12f
                    insetTop = 0
                    insetBottom = 0
                    minWidth = 0
                    setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(ctx, 34)
                    ).apply { marginEnd = dp(ctx, 6) }
                    if (selected) {
                        setBackgroundColor(opt.primary)
                        setTextColor(opt.onPrimary)
                    } else {
                        setBackgroundColor(opt.softBg)
                        setTextColor(opt.softText)
                    }
                    setOnClickListener {
                        state.settings.accentTheme = opt.id
                        onSettingsUpdated()
                        renderAccents()
                    }
                })
            }
        }
        renderAccents()
        accentScroll.addView(accentRow)
        appearanceCard.addView(accentScroll)

        appearanceCard.addView(TextView(ctx).apply {
            text = "Web PWA Domain: dualcalculator.app.bluetext.in"
            textSize = 12f
            setTextColor(activeAccent.primary)
        })
        body.addView(appearanceCard)

        root.addView(body)
        settingsDialog = AlertDialog.Builder(ctx)
            .setTitle("Settings & Accessibility")
            .setView(root)
            .setPositiveButton("Done", null)
            .create()
        settingsDialog.show()
    }

    // --- 4. Interactive Finance & Converter Tools ---

}
