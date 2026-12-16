package `in`.bluetext.dualcalculator

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.ToolOutput
import `in`.bluetext.dualcalculator.calc.ToolTemplate
import `in`.bluetext.dualcalculator.databinding.ActivityToolBinding
import `in`.bluetext.dualcalculator.ui.ToolKind

class ToolActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TOOL_NAME = "extra_tool_name"
        const val EXTRA_ACTION = "extra_action"
        const val ACTION_INSERT = "insert"
        const val ACTION_HISTORY = "history"
        const val EXTRA_INSERT_VALUE = "extra_insert_value"
        const val EXTRA_HISTORY_EXPR = "extra_history_expr"
        const val EXTRA_HISTORY_RESULT = "extra_history_result"
        private const val STATE_INPUTS = "state_inputs"
        private const val STATE_SPINNER_POS = "state_spinner_pos"
        private const val STATE_SPINNER2_POS = "state_spinner2_pos"
    }

    private lateinit var binding: ActivityToolBinding
    private lateinit var tool: ToolKind
    private val inputs = mutableListOf<EditText>()
    private var spinner: Spinner? = null
    private var spinner2: Spinner? = null
    private var currentOutput: ToolOutput? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityToolBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val toolName = intent.getStringExtra(EXTRA_TOOL_NAME) ?: ToolKind.GST.name
        tool = ToolKind.entries.firstOrNull { it.name == toolName } ?: ToolKind.GST

        val template = templateFor(tool)
        binding.tvToolEmoji.text = tool.emoji
        binding.tvToolTitle.text = tool.title
        binding.tvToolSubtitle.text = "${template.name.lowercase().replaceFirstChar { it.uppercase() }} · ${tool.subtitle}"

        binding.btnBack.setOnClickListener { finish() }

        buildToolInputs(savedInstanceState)

        binding.btnInsertCalc.setOnClickListener {
            val out = currentOutput
            if (out == null || out.insertValue.isBlank()) {
                Toast.makeText(this, "Enter valid values first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            setResult(
                RESULT_OK,
                Intent()
                    .putExtra(EXTRA_ACTION, ACTION_INSERT)
                    .putExtra(EXTRA_INSERT_VALUE, out.insertValue)
            )
            finish()
        }

        binding.btnSaveHistory.setOnClickListener {
            val out = currentOutput
            if (out == null || out.insertValue.isBlank()) {
                Toast.makeText(this, R.string.enter_valid_values_first, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val delivered = `in`.bluetext.dualcalculator.calc.ToolResultBus.saveToHistory(
                out.historyExpr,
                out.insertValue
            )
            if (!delivered) {
                val storage = `in`.bluetext.dualcalculator.data.CalculatorStorage(this)
                val appState = storage.load()
                val targetSession = appState.sessions.firstOrNull { it.id == appState.primarySessionId }
                    ?: appState.sessions.firstOrNull()
                if (targetSession != null) {
                    targetSession.rows.add(
                        `in`.bluetext.dualcalculator.model.CalculationRow(out.historyExpr, out.insertValue)
                    )
                    storage.save(appState)
                }
            }
            Toast.makeText(this, R.string.saved_to_master_history, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_INPUTS, ArrayList(inputs.map { it.text.toString() }))
        spinner?.let { outState.putInt(STATE_SPINNER_POS, it.selectedItemPosition) }
        spinner2?.let { outState.putInt(STATE_SPINNER2_POS, it.selectedItemPosition) }
    }

    private fun templateFor(kind: ToolKind): ToolTemplate = when (kind) {
        ToolKind.GST, ToolKind.EMI, ToolKind.MORTGAGE, ToolKind.INTEREST,
        ToolKind.DISCOUNT, ToolKind.PROFIT_MARGIN, ToolKind.UNIT_PRICE,
        ToolKind.SALARY, ToolKind.SIP, ToolKind.ROI, ToolKind.INFLATION,
        ToolKind.CREDIT_CARD -> ToolTemplate.FINANCE

        ToolKind.BMI, ToolKind.BMR_TDEE -> ToolTemplate.HEALTH

        ToolKind.QUADRATIC, ToolKind.ASPECT_RATIO -> ToolTemplate.MATH

        ToolKind.CURRENCY, ToolKind.UNIT, ToolKind.DATE_AGE,
        ToolKind.TIP, ToolKind.FUEL_COST, ToolKind.ELECTRICITY -> ToolTemplate.CONVERTER
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun addInput(label: String, defaultVal: String, isDate: Boolean = false): EditText {
        val til = TextInputLayout(this).apply {
            hint = label
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(dp(16).toFloat(), dp(16).toFloat(), dp(16).toFloat(), dp(16).toFloat())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        val et = TextInputEditText(til.context).apply {
            setText(defaultVal)
            inputType = if (isDate) {
                InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_DATE
            } else {
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            }
        }
        til.addView(et)
        binding.inputsContainer.addView(til)
        inputs.add(et)
        return et
    }

    private fun addSpinner(options: List<String>, savedPos: Int, isSecond: Boolean = false): Spinner {
        val sp = Spinner(this).apply {
            adapter = ArrayAdapter(this@ToolActivity, android.R.layout.simple_spinner_dropdown_item, options)
            if (savedPos in options.indices) setSelection(savedPos)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply { bottomMargin = dp(12) }
        }
        binding.inputsContainer.addView(sp)
        if (isSecond) spinner2 = sp else spinner = sp
        return sp
    }

    private fun num(index: Int, fallback: Double = 0.0): Double =
        inputs.getOrNull(index)?.text?.toString()?.toDoubleOrNull() ?: fallback

    private fun str(index: Int): String = inputs.getOrNull(index)?.text?.toString().orEmpty()

    private fun buildToolInputs(savedState: Bundle?) {
        val savedInputs = savedState?.getStringArrayList(STATE_INPUTS)
        val savedSpinner = savedState?.getInt(STATE_SPINNER_POS, 0) ?: 0
        val savedSpinner2 = savedState?.getInt(STATE_SPINNER2_POS, 4) ?: 4

        fun def(idx: Int, fallback: String): String = savedInputs?.getOrNull(idx) ?: fallback

        when (tool) {
            ToolKind.GST -> {
                addInput("Base Amount", def(0, "1000"))
                addInput("GST %", def(1, "18"))
            }
            ToolKind.EMI -> {
                addInput("Loan Principal", def(0, "100000"))
                addInput("Annual Interest %", def(1, "9.5"))
                addInput("Tenure (Months)", def(2, "12"))
            }
            ToolKind.MORTGAGE -> {
                addInput("Property Price", def(0, "5000000"))
                addInput("Down Payment", def(1, "1000000"))
                addInput("Annual Rate %", def(2, "8.5"))
                addInput("Tenure (Years)", def(3, "20"))
            }
            ToolKind.INTEREST -> {
                addInput("Principal", def(0, "50000"))
                addInput("Annual Rate %", def(1, "7.5"))
                addInput("Years", def(2, "3"))
            }
            ToolKind.DISCOUNT -> {
                addInput("Original Price", def(0, "1200"))
                addInput("Discount %", def(1, "15"))
            }
            ToolKind.CURRENCY -> {
                val keys = ToolMath.CURRENCY_RATES.keys.toList()
                addInput("Amount", def(0, "100"))
                addSpinner(keys, savedSpinner, isSecond = false)
                addSpinner(keys, savedSpinner2, isSecond = true)
            }
            ToolKind.UNIT -> {
                addInput("Value", def(0, "10"))
                addSpinner(ToolMath.UNIT_LIST.map { it.first }, savedSpinner, isSecond = false)
            }
            ToolKind.DATE_AGE -> {
                addInput("Start (YYYY-MM-DD)", def(0, "2026-01-01"), isDate = true)
                addInput("End (YYYY-MM-DD)", def(1, ToolMath.todayUtc()), isDate = true)
            }
            ToolKind.TIP -> {
                addInput("Bill Total", def(0, "850"))
                addInput("Tip %", def(1, "10"))
                addInput("People", def(2, "4"))
            }
            ToolKind.PROFIT_MARGIN -> {
                addInput("Cost Price", def(0, "500"))
                addInput("Selling Price", def(1, "650"))
            }
            ToolKind.UNIT_PRICE -> {
                addInput("Total Price", def(0, "240"))
                addInput("Quantity / Weight", def(1, "1.5"))
            }
            ToolKind.SALARY -> {
                addInput("Hourly / Daily Rate", def(0, "500"))
                addInput("Hours / Days Worked", def(1, "26"))
            }
            ToolKind.FUEL_COST -> {
                addInput("Distance (km)", def(0, "120"))
                addInput("Mileage (km/L)", def(1, "18"))
                addInput("Fuel Price / L", def(2, "105"))
            }
            ToolKind.BMI -> {
                addInput("Weight (kg)", def(0, "70"))
                addInput("Height (cm)", def(1, "172"))
            }
            ToolKind.SIP -> {
                addInput("Monthly SIP", def(0, "5000"))
                addInput("Annual Return %", def(1, "12"))
                addInput("Years", def(2, "10"))
            }
            ToolKind.ROI -> {
                addInput("Cost / Invested", def(0, "10000"))
                addInput("Current Value", def(1, "13500"))
            }
            ToolKind.INFLATION -> {
                addInput("Present Amount", def(0, "100000"))
                addInput("Inflation Rate %", def(1, "6"))
                addInput("Years", def(2, "10"))
            }
            ToolKind.CREDIT_CARD -> {
                addInput("Card Balance", def(0, "50000"))
                addInput("Annual APR %", def(1, "36"))
                addInput("Monthly Payment", def(2, "3000"))
            }
            ToolKind.BMR_TDEE -> {
                addInput("Weight (kg)", def(0, "70"))
                addInput("Height (cm)", def(1, "172"))
                addInput("Age (years)", def(2, "28"))
            }
            ToolKind.ELECTRICITY -> {
                addInput("Watts (W)", def(0, "1500"))
                addInput("Hours / Day", def(1, "5"))
                addInput("Rate / kWh", def(2, "8"))
            }
            ToolKind.QUADRATIC -> {
                addInput("a", def(0, "1"))
                addInput("b", def(1, "-5"))
                addInput("c", def(2, "6"))
            }
            ToolKind.ASPECT_RATIO -> {
                addInput("Width (px)", def(0, "1920"))
                addInput("Height (px)", def(1, "1080"))
            }
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { recalculate() }
        }
        inputs.forEach { it.addTextChangedListener(watcher) }

        val spListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) { recalculate() }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
        spinner?.onItemSelectedListener = spListener
        spinner2?.onItemSelectedListener = spListener

        recalculate()
    }

    private fun recalculate() {
        val out = when (tool) {
            ToolKind.GST -> ToolMath.gst(num(0), num(1))
            ToolKind.EMI -> ToolMath.emi(num(0), num(1), num(2, 1.0))
            ToolKind.MORTGAGE -> ToolMath.mortgage(num(0), num(1), num(2), num(3, 1.0))
            ToolKind.INTEREST -> ToolMath.interest(num(0), num(1), num(2))
            ToolKind.DISCOUNT -> ToolMath.discount(num(0), num(1))
            ToolKind.CURRENCY -> {
                val keys = ToolMath.CURRENCY_RATES.keys.toList()
                val from = keys.getOrElse(spinner?.selectedItemPosition ?: 0) { "USD" }
                val to = keys.getOrElse(spinner2?.selectedItemPosition ?: 4) { "INR" }
                ToolMath.currency(num(0), from, to)
            }
            ToolKind.UNIT -> ToolMath.unitConvert(num(0), spinner?.selectedItemPosition ?: 0)
            ToolKind.DATE_AGE -> ToolMath.dateDiff(str(0), str(1))
            ToolKind.TIP -> ToolMath.tipSplit(num(0), num(1), num(2, 1.0))
            ToolKind.PROFIT_MARGIN -> ToolMath.profitMargin(num(0), num(1))
            ToolKind.UNIT_PRICE -> ToolMath.unitPrice(num(0), num(1, 1.0))
            ToolKind.SALARY -> ToolMath.salary(num(0), num(1))
            ToolKind.FUEL_COST -> ToolMath.fuelCost(num(0), num(1, 1.0), num(2))
            ToolKind.BMI -> ToolMath.bmi(num(0), num(1, 170.0))
            ToolKind.SIP -> ToolMath.sip(num(0), num(1), num(2, 1.0))
            ToolKind.ROI -> ToolMath.roi(num(0), num(1))
            ToolKind.INFLATION -> ToolMath.inflation(num(0), num(1), num(2))
            ToolKind.CREDIT_CARD -> ToolMath.creditCardPayoff(num(0), num(1), num(2))
            ToolKind.BMR_TDEE -> ToolMath.bmrTdee(num(0), num(1), num(2))
            ToolKind.ELECTRICITY -> ToolMath.electricity(num(0), num(1), num(2))
            ToolKind.QUADRATIC -> ToolMath.quadratic(num(0), num(1), num(2))
            ToolKind.ASPECT_RATIO -> ToolMath.aspectRatio(num(0).toInt(), num(1).toInt())
        }

        val template = templateFor(tool)
        val accentColor = androidx.core.content.ContextCompat.getColor(
            this,
            when (template) {
                ToolTemplate.FINANCE -> R.color.brand_primary
                ToolTemplate.CONVERTER -> R.color.brand_secondary
                ToolTemplate.HEALTH -> R.color.brand_primary
                ToolTemplate.MATH -> R.color.brand_secondary
            }
        )
        binding.tvHeroValue.setTextColor(accentColor)
        binding.cardHero.strokeColor = accentColor

        currentOutput = out
        binding.tvHeroEmoji.text = out.emoji
        binding.tvHeroValue.text = out.heroText
        binding.tvHeroLabel.text = out.detailText

        binding.breakdownContainer.removeAllViews()
        when (template) {
            ToolTemplate.FINANCE -> {
                for ((k, v) in out.breakdown) {
                    val pill = MaterialCardView(this).apply {
                        radius = dp(24).toFloat()
                        cardElevation = 0f
                        strokeWidth = dp(1)
                        strokeColor = accentColor
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(8) }
                    }
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(18), dp(10), dp(18), dp(10))
                    }
                    row.addView(TextView(this).apply {
                        text = k
                        textSize = 13f
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    row.addView(TextView(this).apply {
                        text = v
                        textSize = 14f
                        setTextColor(accentColor)
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                    pill.addView(row)
                    binding.breakdownContainer.addView(pill)
                }
            }
            ToolTemplate.MATH -> {
                val stepsCard = MaterialCardView(this).apply {
                    radius = dp(16).toFloat()
                    cardElevation = 0f
                    strokeWidth = dp(1)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                val col = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                }
                for ((k, v) in out.breakdown) {
                    col.addView(TextView(this).apply {
                        text = "$k: $v"
                        textSize = 14f
                        typeface = android.graphics.Typeface.MONOSPACE
                        setPadding(0, dp(3), 0, dp(3))
                    })
                }
                stepsCard.addView(col)
                binding.breakdownContainer.addView(stepsCard)
            }
            ToolTemplate.HEALTH -> {
                val softBg = androidx.core.content.ContextCompat.getColor(this, R.color.var_chip_bg)
                for ((k, v) in out.breakdown) {
                    val statusCard = MaterialCardView(this).apply {
                        radius = dp(16).toFloat()
                        cardElevation = 0f
                        strokeWidth = 0
                        setCardBackgroundColor(softBg)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(8) }
                    }
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(16), dp(14), dp(16), dp(14))
                    }
                    row.addView(TextView(this).apply {
                        text = k
                        textSize = 14f
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    row.addView(TextView(this).apply {
                        text = v
                        textSize = 15f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                    statusCard.addView(row)
                    binding.breakdownContainer.addView(statusCard)
                }
            }
            ToolTemplate.CONVERTER -> {
                for ((k, v) in out.breakdown) {
                    val rowCard = MaterialCardView(this).apply {
                        radius = dp(16).toFloat()
                        cardElevation = 0f
                        strokeWidth = dp(1)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(8) }
                    }
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(16), dp(12), dp(16), dp(12))
                    }
                    row.addView(TextView(this).apply {
                        text = k
                        textSize = 14f
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    row.addView(TextView(this).apply {
                        text = v
                        textSize = 15f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                    rowCard.addView(row)
                    binding.breakdownContainer.addView(rowCard)
                }
            }
        }
    }
}
