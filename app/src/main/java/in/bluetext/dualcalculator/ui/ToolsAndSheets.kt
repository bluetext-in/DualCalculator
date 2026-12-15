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

enum class ToolKind(val title: String, val subtitle: String, val category: String) {
    GST("GST, Tax & Margin", "Add/remove GST & retail markup", "FINANCE"),
    EMI("Loan & EMI", "Monthly EMI & total interest", "FINANCE"),
    MORTGAGE("Mortgage", "Down payment & amortization", "FINANCE"),
    INTEREST("Simple & Compound Interest", "Principal, rate & tenure", "FINANCE"),
    DISCOUNT("Discount & Percentage", "Final price & savings", "FINANCE"),
    CURRENCY("Currency Converter", "INR, USD, EUR, GBP, AED", "CONVERTER"),
    UNIT("Unit Converter", "Weight, length, volume & area", "CONVERTER"),
    DATE_AGE("Date & Age", "Days between dates", "CONVERTER"),
    TIP("Tip & Bill Splitter", "Split totals per person", "CONVERTER"),
    PROFIT_MARGIN("Profit & Margin", "Cost vs selling price & markup", "FINANCE"),
    UNIT_PRICE("Unit Price", "Compare price per kg/L/piece", "FINANCE"),
    SALARY("Salary & Hourly Pay", "Daily/monthly pay calculator", "FINANCE"),
    FUEL_COST("Fuel Cost", "Trip distance, mileage & cost", "CONVERTER"),
    BMI("BMI Calculator", "Body Mass Index & category", "CONVERTER")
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

    fun showVariablesDialog(
        ctx: Context,
        state: AppState,
        currentValueForStore: () -> String?,
        onInsertVariable: (String) -> Unit,
        onAddVariableClick: () -> Unit,
        onStateChanged: () -> Unit
    ) {
        lateinit var dialog: AlertDialog

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16), dp(ctx, 12), dp(ctx, 16), dp(ctx, 12))
        }

        val scroll = ScrollView(ctx)
        val body = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        fun rebuildBody() {
            body.removeAllViews()
            body.addView(sectionLabel(ctx, "QUICK MEMORY SLOTS"))

            // 2x2 grid for A, B, C, D
            val defaultKeys = CalculatorStorage.DEFAULT_VAR_KEYS
            for (rowIdx in 0..1) {
                val row = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(ctx, 8) }
                }
                for (colIdx in 0..1) {
                    val key = defaultKeys[rowIdx * 2 + colIdx]
                    val value = state.variables[key].orEmpty()
                    val filled = value.isNotBlank()

                    val slotCard = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        setBackgroundResource(if (filled) R.drawable.bg_pane_active else R.drawable.bg_pane_inactive)
                        setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10))
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            if (colIdx == 0) marginEnd = dp(ctx, 6) else marginStart = dp(ctx, 6)
                        }
                        isClickable = true
                        isFocusable = true
                    }
                    val topRow = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }
                    topRow.addView(TextView(ctx).apply {
                        text = "Slot $key"
                        textSize = 12f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    val editBtn = TextView(ctx).apply {
                        text = if (filled) "✎" else "+"
                        textSize = 14f
                        setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary))
                        setPadding(dp(ctx, 6), 0, 0, 0)
                        setOnClickListener {
                            promptEditVariable(ctx, key, value, state.variableNotes[key].orEmpty(), currentValueForStore()) { newVal, newNote ->
                                state.variables[key] = newVal
                                if (newNote.isNotBlank()) state.variableNotes[key] = newNote else state.variableNotes.remove(key)
                                onStateChanged()
                                rebuildBody()
                            }
                        }
                    }
                    topRow.addView(editBtn)
                    slotCard.addView(topRow)

                    slotCard.addView(TextView(ctx).apply {
                        text = if (filled) value else "Empty slot"
                        textSize = if (filled) 20f else 13f
                        setTypeface(null, if (filled) Typeface.BOLD else Typeface.NORMAL)
                        setTextColor(ContextCompat.getColor(ctx, if (filled) R.color.text_primary else R.color.text_secondary))
                        setPadding(0, dp(ctx, 4), 0, 0)
                    })

                    slotCard.setOnClickListener {
                        if (filled) {
                            onInsertVariable(key)
                            dialog.dismiss()
                        } else {
                            val current = currentValueForStore()
                            if (current != null) {
                                state.variables[key] = current
                                onStateChanged()
                                rebuildBody()
                            } else {
                                promptEditVariable(ctx, key, value, "", null) { newVal, newNote ->
                                    state.variables[key] = newVal
                                    if (newNote.isNotBlank()) state.variableNotes[key] = newNote
                                    onStateChanged()
                                    rebuildBody()
                                }
                            }
                        }
                    }
                    row.addView(slotCard)
                }
                body.addView(row)
            }

            val customEntries = state.variables.entries.filter { it.key !in defaultKeys }
            val presetHeader = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            presetHeader.addView(sectionLabel(ctx, "SAVED SHOPKEEPER PRESETS").apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            presetHeader.addView(TextView(ctx).apply {
                text = "${customEntries.size} active"
                textSize = 12f
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            })
            body.addView(presetHeader)

            if (customEntries.isEmpty()) {
                val emptyBox = cardBox(ctx)
                emptyBox.addView(TextView(ctx).apply {
                    text = "Save frequent prices or rates (e.g. Milk, GST_18, Delivery) for 1-tap reuse."
                    textSize = 13f
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                })
                val seedBtn = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = "+ Add Sample Shopkeeper Presets"
                    textSize = 12f
                    setBackgroundColor(ContextCompat.getColor(ctx, R.color.var_chip_bg))
                    setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(ctx, 8) }
                    setOnClickListener {
                        state.variables.putIfAbsent("Milk", "45.5")
                        state.variableNotes.putIfAbsent("Milk", "45.50 per liter")
                        state.variables.putIfAbsent("GST_18", "18")
                        state.variableNotes.putIfAbsent("GST_18", "18% standard tax")
                        state.variables.putIfAbsent("Sugar_kg", "42")
                        state.variableNotes.putIfAbsent("Sugar_kg", "42.00 per kg")
                        state.variables.putIfAbsent("Delivery", "25")
                        state.variableNotes.putIfAbsent("Delivery", "25.00 flat fee")
                        onStateChanged()
                        rebuildBody()
                    }
                }
                emptyBox.addView(seedBtn)
                body.addView(emptyBox)
            } else {
                for ((name, valStr) in customEntries) {
                    val card = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setBackgroundResource(R.drawable.bg_pane_inactive)
                        setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10))
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(ctx, 8) }
                    }
                    val info = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    info.addView(TextView(ctx).apply {
                        text = name
                        textSize = 14f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    })
                    val note = state.variableNotes[name]
                    info.addView(TextView(ctx).apply {
                        text = if (!note.isNullOrBlank()) "$valStr · $note" else (valStr.ifBlank { "Not set" })
                        textSize = 12f
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                    })
                    info.setOnClickListener {
                        promptEditVariable(ctx, name, valStr, note.orEmpty(), currentValueForStore()) { newVal, newNote ->
                            state.variables[name] = newVal
                            if (newNote.isNotBlank()) state.variableNotes[name] = newNote else state.variableNotes.remove(name)
                            onStateChanged()
                            rebuildBody()
                        }
                    }
                    card.addView(info)

                    if (valStr.isNotBlank()) {
                        card.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                            text = "Insert"
                            textSize = 12f
                            setBackgroundColor(ContextCompat.getColor(ctx, R.color.var_chip_bg))
                            setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary))
                            insetTop = 0
                            insetBottom = 0
                            minWidth = 0
                            setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0)
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                dp(ctx, 34)
                            ).apply { marginEnd = dp(ctx, 4) }
                            setOnClickListener {
                                onInsertVariable(name)
                                dialog.dismiss()
                            }
                        })
                    }

                    card.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                        text = "✕"
                        textSize = 12f
                        insetTop = 0
                        insetBottom = 0
                        minWidth = 0
                        setPadding(dp(ctx, 8), 0, dp(ctx, 8), 0)
                        layoutParams = LinearLayout.LayoutParams(dp(ctx, 34), dp(ctx, 34))
                        setOnClickListener {
                            state.variables.remove(name)
                            state.variableNotes.remove(name)
                            onStateChanged()
                            rebuildBody()
                        }
                    })

                    body.addView(card)
                }
            }
        }

        rebuildBody()
        scroll.addView(body)
        root.addView(scroll)

        dialog = AlertDialog.Builder(ctx)
            .setTitle("Variables & Inventory")
            .setView(root)
            .setPositiveButton("+ Add Var") { _, _ -> onAddVariableClick() }
            .setNegativeButton("Close", null)
            .create()
        dialog.show()
    }

    private fun promptEditVariable(
        ctx: Context,
        name: String,
        currentVal: String,
        currentNote: String,
        calcValue: String?,
        onSave: (String, String) -> Unit
    ) {
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 18), dp(ctx, 8), dp(ctx, 18), 0)
        }
        val etVal = EditText(ctx).apply {
            hint = "Numeric value"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            setText(currentVal.ifBlank { calcValue.orEmpty() })
        }
        val etNote = EditText(ctx).apply {
            hint = "Optional label (e.g. per liter)"
            setText(currentNote)
        }
        box.addView(etVal)
        box.addView(etNote)

        AlertDialog.Builder(ctx)
            .setTitle("Edit $name")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                onSave(etVal.text.toString().trim(), etNote.text.toString().trim())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // --- 2. History & Export Dialog ---

    fun showHistoryDialog(ctx: Context, state: AppState) {
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), dp(ctx, 8))
        }

        var totalRows = 0
        var combinedSum = BigDecimal.ZERO
        for (s in state.sessions) {
            totalRows += s.rows.size
            for (r in s.rows) {
                r.result.toBigDecimalOrNull()?.let { combinedSum = combinedSum.add(it) }
            }
        }
        val combinedStr = ExpressionEvaluator.formatDecimal(combinedSum)

        // Summary Row
        val summaryRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(ctx, 10) }
        }
        fun statCard(label: String, value: String): LinearLayout = LinearLayout(ctx).apply {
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
            addView(TextView(ctx).apply {
                text = value
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            })
        }
        summaryRow.addView(statCard("Combined Σ", combinedStr))
        summaryRow.addView(statCard("Sessions", state.sessions.size.toString()))
        summaryRow.addView(statCard("Rows", totalRows.toString()))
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

        fun renderFiltered() {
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

                for (r in s.rows) {
                    val line = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(0, dp(ctx, 3), 0, 0)
                    }
                    line.addView(TextView(ctx).apply {
                        text = r.expression
                        textSize = 13f
                        typeface = Typeface.MONOSPACE
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    line.addView(TextView(ctx).apply {
                        text = "= ${r.result}"
                        textSize = 13f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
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

        fun buildExportText(csv: Boolean): String {
            val sb = StringBuilder()
            if (csv) {
                sb.appendLine("Session,Expression,Result")
                for (s in state.sessions) {
                    for (r in s.rows) {
                        sb.appendLine("\"${s.name}\",\"${r.expression}\",\"${r.result}\"")
                    }
                }
            } else {
                sb.appendLine("DualCalculator Receipt (Combined Σ = $combinedStr)")
                for (s in state.sessions) {
                    if (s.rows.isEmpty()) continue
                    sb.appendLine("\n[${s.name}]")
                    for (r in s.rows) {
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
        btnRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Copy All Σ"
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 48), 1f).apply { marginEnd = dp(ctx, 6) }
            setOnClickListener {
                val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Totals", buildExportText(csv = false)))
                Toast.makeText(ctx, "Receipt copied", Toast.LENGTH_SHORT).show()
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
            "Switch Pane" to "L1 / R1 or Alt+◀/▶",
            "Store Var" to "Ctrl + S",
            "Evaluate" to "Enter / Gamepad X",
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
        AlertDialog.Builder(ctx)
            .setTitle("Settings & Accessibility")
            .setView(root)
            .setPositiveButton("Done", null)
            .show()
    }

    // --- 4. Interactive Finance & Converter Tools ---

    fun showToolDialog(
        ctx: Context,
        kind: ToolKind,
        onInsertResult: (String) -> Unit
    ) {
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 18), dp(ctx, 8), dp(ctx, 18), 0)
        }

        val resultView = TextView(ctx).apply {
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_primary))
            setPadding(0, dp(ctx, 10), 0, dp(ctx, 6))
        }
        val detailView = TextView(ctx).apply {
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        }

        var insertValue = ""

        fun numInput(hint: String, defaultVal: String): EditText = EditText(ctx).apply {
            this.hint = hint
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(defaultVal)
        }

        fun bindChange(vararg fields: EditText, compute: () -> Unit) {
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) = compute()
            }
            fields.forEach { it.addTextChangedListener(watcher) }
            compute()
        }

        when (kind) {
            ToolKind.GST -> {
                val etAmt = numInput("Base Amount", "1000")
                val etRate = numInput("GST %", "18")
                root.addView(etAmt)
                root.addView(etRate)
                bindChange(etAmt, etRate) {
                    val amt = etAmt.text.toString().toDoubleOrNull() ?: 0.0
                    val rate = etRate.text.toString().toDoubleOrNull() ?: 0.0
                    val gst = amt * rate / 100.0
                    val total = amt + gst
                    val excl = if (rate > -100) amt / (1.0 + rate / 100.0) else 0.0
                    insertValue = fmt(total)
                    resultView.text = "Total (Incl. GST): $insertValue"
                    detailView.text = "GST: ${fmt(gst)}  |  Excl. GST from ${fmt(amt)}: ${fmt(excl)}"
                }
            }
            ToolKind.EMI -> {
                val etP = numInput("Loan Principal", "100000")
                val etR = numInput("Annual Interest %", "9.5")
                val etM = numInput("Tenure (Months)", "12")
                root.addView(etP)
                root.addView(etR)
                root.addView(etM)
                bindChange(etP, etR, etM) {
                    val p = etP.text.toString().toDoubleOrNull() ?: 0.0
                    val r = (etR.text.toString().toDoubleOrNull() ?: 0.0) / 1200.0
                    val n = (etM.text.toString().toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                    val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
                    val total = emi * n
                    insertValue = fmt(emi)
                    resultView.text = "Monthly EMI: $insertValue"
                    detailView.text = "Total Interest: ${fmt(total - p)}  |  Total Payment: ${fmt(total)}"
                }
            }
            ToolKind.MORTGAGE -> {
                val etPrice = numInput("Property Price", "5000000")
                val etDown = numInput("Down Payment", "1000000")
                val etRate = numInput("Annual Rate %", "8.5")
                val etYears = numInput("Tenure (Years)", "20")
                root.addView(etPrice)
                root.addView(etDown)
                root.addView(etRate)
                root.addView(etYears)
                bindChange(etPrice, etDown, etRate, etYears) {
                    val p = ((etPrice.text.toString().toDoubleOrNull() ?: 0.0) -
                        (etDown.text.toString().toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
                    val r = (etRate.text.toString().toDoubleOrNull() ?: 0.0) / 1200.0
                    val n = ((etYears.text.toString().toDoubleOrNull() ?: 1.0) * 12.0).coerceAtLeast(1.0)
                    val pay = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
                    insertValue = fmt(pay)
                    resultView.text = "Monthly Payment: $insertValue"
                    detailView.text = "Loan: ${fmt(p)}  |  Total Interest: ${fmt(pay * n - p)}"
                }
            }
            ToolKind.INTEREST -> {
                val etP = numInput("Principal", "50000")
                val etR = numInput("Annual Rate %", "7.5")
                val etY = numInput("Years", "3")
                root.addView(etP)
                root.addView(etR)
                root.addView(etY)
                bindChange(etP, etR, etY) {
                    val p = etP.text.toString().toDoubleOrNull() ?: 0.0
                    val r = (etR.text.toString().toDoubleOrNull() ?: 0.0) / 100.0
                    val t = etY.text.toString().toDoubleOrNull() ?: 0.0
                    val si = p * r * t
                    val ci = p * (1 + r).pow(t) - p
                    insertValue = fmt(p + ci)
                    resultView.text = "Compound Total: $insertValue"
                    detailView.text = "Compound Int: ${fmt(ci)}  |  Simple Int: ${fmt(si)} (Total ${fmt(p + si)})"
                }
            }
            ToolKind.DISCOUNT -> {
                val etPrice = numInput("Original Price", "1200")
                val etDisc = numInput("Discount %", "15")
                root.addView(etPrice)
                root.addView(etDisc)
                bindChange(etPrice, etDisc) {
                    val price = etPrice.text.toString().toDoubleOrNull() ?: 0.0
                    val disc = etDisc.text.toString().toDoubleOrNull() ?: 0.0
                    val saved = price * disc / 100.0
                    val finalPrice = price - saved
                    insertValue = fmt(finalPrice)
                    resultView.text = "Final Price: $insertValue"
                    detailView.text = "You save: ${fmt(saved)}"
                }
            }
            ToolKind.CURRENCY -> {
                val ratesToInr = linkedMapOf(
                    "USD" to 84.5, "EUR" to 91.2, "GBP" to 107.0, "AED" to 23.0, "INR" to 1.0
                )
                val keys = ratesToInr.keys.toList()
                val spFrom = Spinner(ctx).apply {
                    adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, keys)
                    setSelection(0)
                }
                val spTo = Spinner(ctx).apply {
                    adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, keys)
                    setSelection(4)
                }
                val etAmt = numInput("Amount", "100")
                root.addView(etAmt)
                root.addView(spFrom)
                root.addView(spTo)
                fun calc() {
                    val amt = etAmt.text.toString().toDoubleOrNull() ?: 0.0
                    val from = keys[spFrom.selectedItemPosition]
                    val to = keys[spTo.selectedItemPosition]
                    val res = amt * (ratesToInr[from] ?: 1.0) / (ratesToInr[to] ?: 1.0)
                    insertValue = fmt(res)
                    resultView.text = "$insertValue $to"
                    detailView.text = "Offline reference rate: 1 $from ≈ ${fmt((ratesToInr[from] ?: 1.0) / (ratesToInr[to] ?: 1.0))} $to"
                }
                val listener = object : android.widget.AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: android.widget.AdapterView<*>?, p1: View?, p2: Int, p3: Long) = calc()
                    override fun onNothingSelected(p0: android.widget.AdapterView<*>?) {}
                }
                spFrom.onItemSelectedListener = listener
                spTo.onItemSelectedListener = listener
                bindChange(etAmt) { calc() }
            }
            ToolKind.UNIT -> {
                val units = listOf(
                    "kg → lb (×2.20462)" to 2.20462,
                    "lb → kg (×0.45359)" to 0.453592,
                    "m → ft (×3.28084)" to 3.28084,
                    "ft → m (×0.3048)" to 0.3048,
                    "L → mL (×1000)" to 1000.0,
                    "sqft → sqm (×0.0929)" to 0.092903
                )
                val sp = Spinner(ctx).apply {
                    adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, units.map { it.first })
                }
                val etVal = numInput("Value", "10")
                root.addView(etVal)
                root.addView(sp)
                fun calc() {
                    val v = etVal.text.toString().toDoubleOrNull() ?: 0.0
                    val factor = units[sp.selectedItemPosition].second
                    insertValue = fmt(v * factor)
                    resultView.text = "Result: $insertValue"
                    detailView.text = units[sp.selectedItemPosition].first
                }
                sp.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: android.widget.AdapterView<*>?, p1: View?, p2: Int, p3: Long) = calc()
                    override fun onNothingSelected(p0: android.widget.AdapterView<*>?) {}
                }
                bindChange(etVal) { calc() }
            }
            ToolKind.DATE_AGE -> {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val etFrom = EditText(ctx).apply { hint = "Start (YYYY-MM-DD)"; setText("2026-01-01") }
                val etTo = EditText(ctx).apply { hint = "End (YYYY-MM-DD)"; setText(today) }
                root.addView(etFrom)
                root.addView(etTo)
                bindChange(etFrom, etTo) {
                    val fmtDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    try {
                        val d1 = fmtDate.parse(etFrom.text.toString().trim())
                        val d2 = fmtDate.parse(etTo.text.toString().trim())
                        if (d1 != null && d2 != null) {
                            val days = kotlin.math.abs((d2.time - d1.time) / (1000L * 60 * 60 * 24))
                            insertValue = days.toString()
                            resultView.text = "$days days"
                            detailView.text = "${days / 7} weeks · ~${fmt(days / 30.4375)} months"
                        }
                    } catch (_: Exception) {
                        resultView.text = "Enter YYYY-MM-DD"
                        detailView.text = ""
                    }
                }
            }
            ToolKind.TIP -> {
                val etBill = numInput("Bill Total", "850")
                val etTip = numInput("Tip %", "10")
                val etPeople = numInput("People", "4")
                root.addView(etBill)
                root.addView(etTip)
                root.addView(etPeople)
                bindChange(etBill, etTip, etPeople) {
                    val bill = etBill.text.toString().toDoubleOrNull() ?: 0.0
                    val tip = etTip.text.toString().toDoubleOrNull() ?: 0.0
                    val ppl = (etPeople.text.toString().toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                    val total = bill * (1 + tip / 100.0)
                    val perPerson = total / ppl
                    insertValue = fmt(perPerson)
                    resultView.text = "Per Person: $insertValue"
                    detailView.text = "Grand Total: ${fmt(total)} (Tip ${fmt(total - bill)})"
                }
            }
            ToolKind.PROFIT_MARGIN -> {
                val etCost = numInput("Cost Price", "500")
                val etSell = numInput("Selling Price", "650")
                root.addView(etCost)
                root.addView(etSell)
                bindChange(etCost, etSell) {
                    val c = etCost.text.toString().toDoubleOrNull() ?: 0.0
                    val s = etSell.text.toString().toDoubleOrNull() ?: 0.0
                    val profit = s - c
                    val markup = if (c > 0) profit / c * 100.0 else 0.0
                    val margin = if (s > 0) profit / s * 100.0 else 0.0
                    insertValue = fmt(profit)
                    resultView.text = "Profit: $insertValue"
                    detailView.text = "Markup: ${fmt(markup)}%  |  Margin: ${fmt(margin)}%"
                }
            }
            ToolKind.UNIT_PRICE -> {
                val etPrice = numInput("Total Price", "240")
                val etQty = numInput("Quantity / Weight", "1.5")
                root.addView(etPrice)
                root.addView(etQty)
                bindChange(etPrice, etQty) {
                    val p = etPrice.text.toString().toDoubleOrNull() ?: 0.0
                    val q = (etQty.text.toString().toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
                    val perUnit = p / q
                    insertValue = fmt(perUnit)
                    resultView.text = "Price per Unit: $insertValue"
                    detailView.text = "${fmt(p)} ÷ ${fmt(q)}"
                }
            }
            ToolKind.SALARY -> {
                val etRate = numInput("Hourly / Daily Rate", "500")
                val etCount = numInput("Hours / Days Worked", "26")
                root.addView(etRate)
                root.addView(etCount)
                bindChange(etRate, etCount) {
                    val r = etRate.text.toString().toDoubleOrNull() ?: 0.0
                    val c = etCount.text.toString().toDoubleOrNull() ?: 0.0
                    val tot = r * c
                    insertValue = fmt(tot)
                    resultView.text = "Total Pay: $insertValue"
                    detailView.text = "${fmt(r)} × ${fmt(c)}"
                }
            }
            ToolKind.FUEL_COST -> {
                val etDist = numInput("Distance (km)", "120")
                val etMil = numInput("Mileage (km/L)", "18")
                val etFuel = numInput("Fuel Price / L", "105")
                root.addView(etDist)
                root.addView(etMil)
                root.addView(etFuel)
                bindChange(etDist, etMil, etFuel) {
                    val d = etDist.text.toString().toDoubleOrNull() ?: 0.0
                    val m = (etMil.text.toString().toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                    val f = etFuel.text.toString().toDoubleOrNull() ?: 0.0
                    val liters = d / m
                    val cost = liters * f
                    insertValue = fmt(cost)
                    resultView.text = "Fuel Cost: $insertValue"
                    detailView.text = "Fuel needed: ${fmt(liters)} L"
                }
            }
            ToolKind.BMI -> {
                val etW = numInput("Weight (kg)", "70")
                val etH = numInput("Height (cm)", "172")
                root.addView(etW)
                root.addView(etH)
                bindChange(etW, etH) {
                    val w = etW.text.toString().toDoubleOrNull() ?: 0.0
                    val hM = ((etH.text.toString().toDoubleOrNull() ?: 170.0) / 100.0).coerceAtLeast(0.5)
                    val bmi = w / (hM * hM)
                    val cat = when {
                        bmi < 18.5 -> "Underweight"
                        bmi < 25.0 -> "Normal"
                        bmi < 30.0 -> "Overweight"
                        else -> "Obese"
                    }
                    insertValue = fmt(bmi)
                    resultView.text = "BMI: $insertValue ($cat)"
                    detailView.text = "Normal range: 18.5 – 24.9"
                }
            }
        }

        val heroCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_scallop_badge)
            setPadding(dp(ctx, 14), dp(ctx, 14), dp(ctx, 14), dp(ctx, 14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(ctx, 12) }
        }
        heroCard.addView(resultView)
        heroCard.addView(detailView)
        root.addView(heroCard)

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
            text = kind.title
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            setPadding(dp(ctx, 18), 0, dp(ctx, 18), dp(ctx, 4))
        })
        sheetWrap.addView(root)

        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), 0)
        }
        btnRow.addView(MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Close"
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 48), 1f).apply { marginEnd = dp(ctx, 8) }
            setOnClickListener { sheet.dismiss() }
        })
        btnRow.addView(MaterialButton(ctx).apply {
            text = "Insert to Calc"
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_primary))
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_on_primary))
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 48), 1f)
            setOnClickListener {
                if (insertValue.isNotBlank()) onInsertResult(insertValue)
                sheet.dismiss()
            }
        })
        sheetWrap.addView(btnRow)
        sheet.setContentView(sheetWrap)
        sheet.show()
    }

    private fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "0"
        return ExpressionEvaluator.formatDecimal(BigDecimal.valueOf(v))
    }
}
