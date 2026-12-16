package `in`.bluetext.dualcalculator

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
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
    }

    private lateinit var binding: ActivityToolBinding
    private lateinit var tool: ToolKind
    private val inputs = mutableListOf<EditText>()
    private var spinner: Spinner? = null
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
                Toast.makeText(this, "Enter valid values first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            setResult(
                RESULT_OK,
                Intent()
                    .putExtra(EXTRA_ACTION, ACTION_HISTORY)
                    .putExtra(EXTRA_HISTORY_EXPR, out.historyExpr)
                    .putExtra(EXTRA_HISTORY_RESULT, out.insertValue)
            )
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_INPUTS, ArrayList(inputs.map { it.text.toString() }))
        spinner?.let { outState.putInt(STATE_SPINNER_POS, it.selectedItemPosition) }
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

    private fun addSpinner(options: List<String>, savedPos: Int): Spinner {
        val sp = Spinner(this).apply {
            adapter = ArrayAdapter(this@ToolActivity, android.R.layout.simple_spinner_dropdown_item, options)
            if (savedPos in options.indices) setSelection(savedPos)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply { bottomMargin = dp(12) }
        }
        binding.inputsContainer.addView(sp)
        spinner = sp
        return sp
    }

    private fun num(index: Int): Double = inputs.getOrNull(index)?.text?.toString()?.toDoubleOrNull() ?: 0.0
    private fun str(index: Int): String = inputs.getOrNull(index)?.text?.toString().orEmpty()

    private fun buildToolInputs(savedState: Bundle?) {
        val savedInputs = savedState?.getStringArrayList(STATE_INPUTS)
        val savedSpinner = savedState?.getInt(STATE_SPINNER_POS, 0) ?: 0

        fun def(idx: Int, fallback: String): String = savedInputs?.getOrNull(idx) ?: fallback

        when (tool) {
            ToolKind.GST -> {
                addInput("Amount", def(0, "1000"))
                addInput("GST Rate (%)", def(1, "18"))
            }
            ToolKind.EMI -> {
                addInput("Loan Amount", def(0, "100000"))
                addInput("Annual Interest (%)", def(1, "9.5"))
                addInput("Tenure (Months)", def(2, "12"))
            }
            ToolKind.MORTGAGE -> {
                addInput("Home Price", def(0, "500000"))
                addInput("Down Payment", def(1, "100000"))
                addInput("Annual Rate (%)", def(2, "7.5"))
                addInput("Tenure (Years)", def(3, "20"))
            }
            ToolKind.INTEREST -> {
                addInput("Principal", def(0, "10000"))
                addInput("Annual Rate (%)", def(1, "8"))
                addInput("Years", def(2, "3"))
            }
            ToolKind.DISCOUNT -> {
                addInput("Original Price", def(0, "1500"))
                addInput("Discount (%)", def(1, "20"))
            }
            ToolKind.PROFIT_MARGIN -> {
                addInput("Cost Price", def(0, "400"))
                addInput("Selling Price", def(1, "550"))
            }
            ToolKind.UNIT_PRICE -> {
                addInput("Total Price", def(0, "240"))
                addInput("Quantity (kg/L/pcs)", def(1, "3"))
            }
            ToolKind.SALARY -> {
                addInput("Monthly Salary", def(0, "30000"))
                addInput("Working Days / Month", def(1, "26"))
            }
            ToolKind.SIP -> {
                addInput("Monthly Investment", def(0, "5000"))
                addInput("Expected Return (% p.a.)", def(1, "12"))
                addInput("Years", def(2, "10"))
            }
            ToolKind.ROI -> {
                addInput("Amount Invested", def(0, "10000"))
                addInput("Amount Returned", def(1, "13500"))
            }
            ToolKind.INFLATION -> {
                addInput("Current Amount", def(0, "10000"))
                addInput("Inflation Rate (% p.a.)", def(1, "6"))
                addInput("Years", def(2, "10"))
            }
            ToolKind.CREDIT_CARD -> {
                addInput("Card Balance", def(0, "50000"))
                addInput("APR (%)", def(1, "36"))
                addInput("Monthly Payment", def(2, "3500"))
            }
            ToolKind.CURRENCY -> {
                addSpinner(
                    listOf("USD → INR (83.5)", "EUR → INR (90.2)", "GBP → INR (105.8)", "AED → INR (22.7)", "INR → USD (0.012)"),
                    savedSpinner
                )
                addInput("Amount", def(0, "100"))
            }
            ToolKind.UNIT -> {
                addSpinner(
                    listOf("kg → lb (2.2046)", "lb → kg (0.4536)", "cm → in (0.3937)", "in → cm (2.54)", "km → mi (0.6214)", "L → gal (0.2642)"),
                    savedSpinner
                )
                addInput("Value", def(0, "10"))
            }
            ToolKind.DATE_AGE -> {
                addInput("Start Date (YYYY-MM-DD)", def(0, "2026-01-01"), isDate = true)
                addInput("End Date (YYYY-MM-DD)", def(1, "2026-12-31"), isDate = true)
            }
            ToolKind.TIP -> {
                addInput("Bill Amount", def(0, "1200"))
                addInput("Tip (%)", def(1, "10"))
                addInput("People", def(2, "4"))
            }
            ToolKind.FUEL_COST -> {
                addInput("Distance (km)", def(0, "150"))
                addInput("Mileage (km/L)", def(1, "18"))
                addInput("Fuel Price / L", def(2, "105"))
            }
            ToolKind.ELECTRICITY -> {
                addInput("Appliance Watts", def(0, "1500"))
                addInput("Hours / Day", def(1, "4"))
                addInput("Tariff / kWh", def(2, "8"))
            }
            ToolKind.BMI -> {
                addInput("Weight (kg)", def(0, "70"))
                addInput("Height (cm)", def(1, "175"))
            }
            ToolKind.BMR_TDEE -> {
                addInput("Weight (kg)", def(0, "70"))
                addInput("Height (cm)", def(1, "175"))
                addInput("Age (years)", def(2, "28"))
            }
            ToolKind.QUADRATIC -> {
                addInput("a (x²)", def(0, "1"))
                addInput("b (x)", def(1, "-5"))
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
        spinner?.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: android.widget.AdapterView<*>?, p1: android.view.View?, p2: Int, p3: Long) {
                recalculate()
            }
            override fun onNothingSelected(p0: android.widget.AdapterView<*>?) {}
        }

        recalculate()
    }

    private fun recalculate() {
        val out = when (tool) {
            ToolKind.GST -> ToolMath.gst(num(0), num(1))
            ToolKind.EMI -> ToolMath.emi(num(0), num(1), num(2).toInt())
            ToolKind.MORTGAGE -> ToolMath.mortgage(num(0), num(1), num(2), num(3).toInt())
            ToolKind.INTEREST -> ToolMath.interest(num(0), num(1), num(2))
            ToolKind.DISCOUNT -> ToolMath.discount(num(0), num(1))
            ToolKind.PROFIT_MARGIN -> ToolMath.profitMargin(num(0), num(1))
            ToolKind.UNIT_PRICE -> ToolMath.unitPrice(num(0), num(1))
            ToolKind.SALARY -> ToolMath.salary(num(0), num(1))
            ToolKind.SIP -> ToolMath.sip(num(0), num(1), num(2).toInt())
            ToolKind.ROI -> ToolMath.roi(num(0), num(1))
            ToolKind.INFLATION -> ToolMath.inflation(num(0), num(1), num(2).toInt())
            ToolKind.CREDIT_CARD -> ToolMath.creditCardPayoff(num(0), num(1), num(2))
            ToolKind.CURRENCY -> {
                val rates = listOf(83.5 to "USD → INR", 90.2 to "EUR → INR", 105.8 to "GBP → INR", 22.7 to "AED → INR", 0.012 to "INR → USD")
                val (rate, label) = rates.getOrElse(spinner?.selectedItemPosition ?: 0) { 83.5 to "USD → INR" }
                ToolMath.currency(num(0), rate, label)
            }
            ToolKind.UNIT -> {
                val factors = listOf(2.2046 to "lb", 0.4536 to "kg", 0.3937 to "in", 2.54 to "cm", 0.6214 to "mi", 0.2642 to "gal")
                val (factor, label) = factors.getOrElse(spinner?.selectedItemPosition ?: 0) { 2.2046 to "lb" }
                ToolMath.unitConvert(num(0), factor, label)
            }
            ToolKind.DATE_AGE -> ToolMath.dateDiff(str(0), str(1))
            ToolKind.TIP -> ToolMath.tipSplit(num(0), num(1), num(2).toInt())
            ToolKind.FUEL_COST -> ToolMath.fuelCost(num(0), num(1), num(2))
            ToolKind.ELECTRICITY -> ToolMath.electricity(num(0), num(1), num(2))
            ToolKind.BMI -> ToolMath.bmi(num(0), num(1))
            ToolKind.BMR_TDEE -> ToolMath.bmrTdee(num(0), num(1), num(2).toInt())
            ToolKind.QUADRATIC -> ToolMath.quadratic(num(0), num(1), num(2))
            ToolKind.ASPECT_RATIO -> ToolMath.aspectRatio(num(0).toInt(), num(1).toInt())
        }

        currentOutput = out
        binding.tvHeroEmoji.text = out.emoji
        binding.tvHeroValue.text = out.heroValue
        binding.tvHeroLabel.text = out.heroLabel

        binding.cardHero.animate().cancel()
        binding.cardHero.scaleX = 0.98f
        binding.cardHero.scaleY = 0.98f
        binding.cardHero.animate().scaleX(1f).scaleY(1f).setDuration(140).start()

        binding.breakdownContainer.removeAllViews()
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
            val tvK = TextView(this).apply {
                text = k
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvV = TextView(this).apply {
                text = v
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            row.addView(tvK)
            row.addView(tvV)
            rowCard.addView(row)
            binding.breakdownContainer.addView(rowCard)
        }
    }
}
