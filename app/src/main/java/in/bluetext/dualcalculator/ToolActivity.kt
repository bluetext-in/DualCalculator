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
        const val EXTRA_TARGET_SESSION_ID = "extra_target_session_id"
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
    private var hapticEnabled = true
    private var hasRenderedOnce = false
    private var lastHeroText: String? = null
    private var lastEmoji: String? = null
    private var lastMood: `in`.bluetext.dualcalculator.calc.Mood? = null
    private val resetSaveBtnRunnable = Runnable {
        if (!isFinishing && !isDestroyed) {
            binding.btnSaveHistory.setText(R.string.save_to_history)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityToolBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val toolName = intent.getStringExtra(EXTRA_TOOL_NAME) ?: ToolKind.GST.name
        tool = ToolKind.entries.firstOrNull { it.name == toolName } ?: ToolKind.GST

        val template = templateFor(tool)
        binding.tvToolEmoji.text = tool.emoji
        binding.tvToolTitle.text = tool.title
        binding.tvToolSubtitle.text = getString(
            R.string.tool_subtitle_format,
            template.name.lowercase().replaceFirstChar { it.uppercase() },
            tool.subtitle
        )

        binding.btnBack.setOnClickListener { finish() }
        hapticEnabled = `in`.bluetext.dualcalculator.data.CalculatorStorage(this).load().settings.hapticFeedback

        buildToolInputs(savedInstanceState)

        binding.btnInsertCalc.setOnClickListener {
            val out = currentOutput
            if (out == null || out.insertValue.isBlank()) {
                Toast.makeText(this, R.string.enter_valid_values_first, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            `in`.bluetext.dualcalculator.ui.Motion.haptic(binding.btnInsertCalc, hapticEnabled)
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
            val storage = `in`.bluetext.dualcalculator.data.CalculatorStorage(this)
            val appState = storage.load()
            val targetId = intent.getStringExtra(EXTRA_TARGET_SESSION_ID)
            if (ToolMath.addHistoryRow(appState, targetId, out.historyExpr, out.insertValue)) {
                storage.save(appState)
                `in`.bluetext.dualcalculator.ui.Motion.haptic(binding.btnSaveHistory, hapticEnabled)
                binding.btnSaveHistory.removeCallbacks(resetSaveBtnRunnable)
                binding.btnSaveHistory.setText(R.string.saved_short)
                binding.btnSaveHistory.postDelayed(resetSaveBtnRunnable, 1000L)
                Toast.makeText(this, R.string.saved_to_master_history, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_INPUTS, ArrayList(inputs.map { it.text.toString() }))
        spinner?.let { outState.putInt(STATE_SPINNER_POS, it.selectedItemPosition) }
        spinner2?.let { outState.putInt(STATE_SPINNER2_POS, it.selectedItemPosition) }
    }

    override fun onDestroy() {
        binding.btnSaveHistory.removeCallbacks(resetSaveBtnRunnable)
        `in`.bluetext.dualcalculator.ui.Motion.cancelAll(binding.cardHero, binding.tvHeroEmoji)
        super.onDestroy()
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
                addInput(getString(R.string.tool_in_base_amount), def(0, "1000"))
                addInput(getString(R.string.tool_in_gst_pct), def(1, "18"))
            }
            ToolKind.EMI -> {
                addInput(getString(R.string.tool_in_loan_principal), def(0, "100000"))
                addInput(getString(R.string.tool_in_annual_interest_pct), def(1, "9.5"))
                addInput(getString(R.string.tool_in_tenure_months), def(2, "12"))
            }
            ToolKind.MORTGAGE -> {
                addInput(getString(R.string.tool_in_property_price), def(0, "5000000"))
                addInput(getString(R.string.tool_in_down_payment), def(1, "1000000"))
                addInput(getString(R.string.tool_in_annual_rate_pct), def(2, "8.5"))
                addInput(getString(R.string.tool_in_tenure_years), def(3, "20"))
            }
            ToolKind.INTEREST -> {
                addInput(getString(R.string.tool_in_principal), def(0, "50000"))
                addInput(getString(R.string.tool_in_annual_rate_pct), def(1, "7.5"))
                addInput(getString(R.string.tool_in_years), def(2, "3"))
            }
            ToolKind.DISCOUNT -> {
                addInput(getString(R.string.tool_in_original_price), def(0, "1200"))
                addInput(getString(R.string.tool_in_discount_pct), def(1, "15"))
            }
            ToolKind.CURRENCY -> {
                val keys = ToolMath.CURRENCY_RATES.keys.toList()
                addInput(getString(R.string.tool_in_amount), def(0, "100"))
                addSpinner(keys, savedSpinner, isSecond = false)
                addSpinner(keys, savedSpinner2, isSecond = true)
            }
            ToolKind.UNIT -> {
                addInput(getString(R.string.tool_in_value), def(0, "10"))
                addSpinner(ToolMath.UNIT_LIST.map { it.first }, savedSpinner, isSecond = false)
            }
            ToolKind.DATE_AGE -> {
                addInput(getString(R.string.tool_in_start_date), def(0, "2026-01-01"), isDate = true)
                addInput(getString(R.string.tool_in_end_date), def(1, ToolMath.todayUtc()), isDate = true)
            }
            ToolKind.TIP -> {
                addInput(getString(R.string.tool_in_bill_total), def(0, "850"))
                addInput(getString(R.string.tool_in_tip_pct), def(1, "10"))
                addInput(getString(R.string.tool_in_people), def(2, "4"))
            }
            ToolKind.PROFIT_MARGIN -> {
                addInput(getString(R.string.tool_in_cost_price), def(0, "500"))
                addInput(getString(R.string.tool_in_selling_price), def(1, "650"))
            }
            ToolKind.UNIT_PRICE -> {
                addInput(getString(R.string.tool_in_total_price), def(0, "240"))
                addInput(getString(R.string.tool_in_qty_weight), def(1, "1.5"))
            }
            ToolKind.SALARY -> {
                addInput(getString(R.string.tool_in_hourly_daily_rate), def(0, "500"))
                addInput(getString(R.string.tool_in_hours_days_worked), def(1, "26"))
            }
            ToolKind.FUEL_COST -> {
                addInput(getString(R.string.tool_in_distance_km), def(0, "120"))
                addInput(getString(R.string.tool_in_mileage_kml), def(1, "18"))
                addInput(getString(R.string.tool_in_fuel_price_l), def(2, "105"))
            }
            ToolKind.BMI -> {
                addInput(getString(R.string.tool_in_weight_kg), def(0, "70"))
                addInput(getString(R.string.tool_in_height_cm), def(1, "172"))
            }
            ToolKind.SIP -> {
                addInput(getString(R.string.tool_in_monthly_sip), def(0, "5000"))
                addInput(getString(R.string.tool_in_annual_return_pct), def(1, "12"))
                addInput(getString(R.string.tool_in_years), def(2, "10"))
            }
            ToolKind.ROI -> {
                addInput(getString(R.string.tool_in_cost_invested), def(0, "10000"))
                addInput(getString(R.string.tool_in_current_value), def(1, "13500"))
            }
            ToolKind.INFLATION -> {
                addInput(getString(R.string.tool_in_present_amount), def(0, "100000"))
                addInput(getString(R.string.tool_in_inflation_rate_pct), def(1, "6"))
                addInput(getString(R.string.tool_in_years), def(2, "10"))
            }
            ToolKind.CREDIT_CARD -> {
                addInput(getString(R.string.tool_in_card_balance), def(0, "50000"))
                addInput(getString(R.string.tool_in_annual_apr_pct), def(1, "36"))
                addInput(getString(R.string.tool_in_monthly_payment), def(2, "3000"))
            }
            ToolKind.BMR_TDEE -> {
                addInput(getString(R.string.tool_in_weight_kg), def(0, "70"))
                addInput(getString(R.string.tool_in_height_cm), def(1, "172"))
                addInput(getString(R.string.tool_in_age_years), def(2, "28"))
            }
            ToolKind.ELECTRICITY -> {
                addInput(getString(R.string.tool_in_watts), def(0, "1500"))
                addInput(getString(R.string.tool_in_hours_day), def(1, "5"))
                addInput(getString(R.string.tool_in_rate_kwh), def(2, "8"))
            }
            ToolKind.QUADRATIC -> {
                addInput(getString(R.string.tool_in_quad_a), def(0, "1"))
                addInput(getString(R.string.tool_in_quad_b), def(1, "-5"))
                addInput(getString(R.string.tool_in_quad_c), def(2, "6"))
            }
            ToolKind.ASPECT_RATIO -> {
                addInput(getString(R.string.tool_in_width_px), def(0, "1920"))
                addInput(getString(R.string.tool_in_height_px), def(1, "1080"))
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
                ToolTemplate.FINANCE -> R.color.tool_accent_finance
                ToolTemplate.CONVERTER -> R.color.tool_accent_converter
                ToolTemplate.HEALTH -> R.color.tool_accent_health
                ToolTemplate.MATH -> R.color.tool_accent_math
            }
        )
        val fb = `in`.bluetext.dualcalculator.calc.ToolFeedback.feedbackFor(
            tool,
            out,
            inputs.map { it.text?.toString()?.toDoubleOrNull() ?: 0.0 }
        )
        val fbMessage = feedbackMessageText(fb.messageKey)
        val heroStrokeColor = when (fb.mood) {
            `in`.bluetext.dualcalculator.calc.Mood.POSITIVE ->
                androidx.core.content.ContextCompat.getColor(this, R.color.mood_positive)
            `in`.bluetext.dualcalculator.calc.Mood.WARNING ->
                androidx.core.content.ContextCompat.getColor(this, R.color.mood_warning)
            `in`.bluetext.dualcalculator.calc.Mood.ERROR ->
                androidx.core.content.ContextCompat.getColor(this, R.color.mood_error)
            `in`.bluetext.dualcalculator.calc.Mood.NEUTRAL -> accentColor
        }

        binding.tvHeroValue.setTextColor(accentColor)
        binding.cardHero.strokeColor = heroStrokeColor

        currentOutput = out
        binding.tvHeroEmoji.text = fb.emoji
        binding.tvHeroEmoji.contentDescription = fbMessage
        binding.tvHeroValue.text = out.heroText
        binding.tvHeroLabel.text = out.detailText
        binding.tvHeroFeedback.text = fbMessage

        if (hasRenderedOnce && !isFinishing && !isDestroyed) {
            val enteringError = fb.mood == `in`.bluetext.dualcalculator.calc.Mood.ERROR &&
                lastMood != `in`.bluetext.dualcalculator.calc.Mood.ERROR &&
                tool != ToolKind.DATE_AGE
            if (enteringError) {
                `in`.bluetext.dualcalculator.ui.Motion.shake(binding.cardHero)
            } else if (out.heroText != lastHeroText) {
                `in`.bluetext.dualcalculator.ui.Motion.pop(binding.cardHero)
            }
            if (fb.emoji != lastEmoji) {
                `in`.bluetext.dualcalculator.ui.Motion.emojiBounce(binding.tvHeroEmoji)
            }
        }
        hasRenderedOnce = true
        lastHeroText = out.heroText
        lastEmoji = fb.emoji
        lastMood = fb.mood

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
                val softBg = androidx.core.content.ContextCompat.getColor(this, R.color.tool_health_soft)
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
                if (tool == ToolKind.CURRENCY || tool == ToolKind.UNIT) {
                    val fromLabel = if (tool == ToolKind.CURRENCY) {
                        val keys = ToolMath.CURRENCY_RATES.keys.toList()
                        "${ToolMath.fmt(num(0))} ${keys.getOrElse(spinner?.selectedItemPosition ?: 0) { "USD" }}"
                    } else {
                        ToolMath.fmt(num(0))
                    }
                    val toLabel = out.heroText
                    val convCard = MaterialCardView(this).apply {
                        radius = dp(16).toFloat()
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
                        setPadding(dp(16), dp(14), dp(16), dp(14))
                    }
                    row.addView(TextView(this).apply {
                        text = fromLabel
                        textSize = 15f
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    row.addView(TextView(this).apply {
                        text = "→"
                        textSize = 16f
                        setTextColor(accentColor)
                        setPadding(dp(12), 0, dp(12), 0)
                    })
                    row.addView(TextView(this).apply {
                        text = toLabel
                        textSize = 15f
                        setTextColor(accentColor)
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                    convCard.addView(row)
                    binding.breakdownContainer.addView(convCard)
                } else {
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

    private fun feedbackMessageText(key: `in`.bluetext.dualcalculator.calc.FeedbackMessage): String = getString(
        when (key) {
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.BMI_UNDERWEIGHT -> R.string.fb_bmi_underweight
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.BMI_NORMAL -> R.string.fb_bmi_normal
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.BMI_OVERWEIGHT -> R.string.fb_bmi_overweight
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.BMI_OBESE -> R.string.fb_bmi_obese
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.BMR_DAILY -> R.string.fb_bmr_daily
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.LOAN_LOW_INTEREST -> R.string.fb_loan_low
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.LOAN_MODERATE_INTEREST -> R.string.fb_loan_moderate
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.LOAN_HIGH_INTEREST -> R.string.fb_loan_high
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.GROWTH_POSITIVE -> R.string.fb_growth_positive
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.INFLATION_INFO -> R.string.fb_inflation_info
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.DISCOUNT_NONE -> R.string.fb_discount_none
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.DISCOUNT_NICE -> R.string.fb_discount_nice
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.DISCOUNT_GREAT -> R.string.fb_discount_great
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.PROFIT_POSITIVE -> R.string.fb_profit_positive
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.PROFIT_LOSS -> R.string.fb_profit_loss
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.PROFIT_ZERO -> R.string.fb_profit_zero
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.CC_TOO_LOW -> R.string.fb_cc_too_low
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.CC_LONG_PAYOFF -> R.string.fb_cc_long
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.CC_OK -> R.string.fb_cc_ok
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.DATE_INVALID -> R.string.fb_date_invalid
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.DATE_OK -> R.string.fb_date_ok
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.QUAD_NOT_QUADRATIC -> R.string.fb_quad_not_quadratic
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.QUAD_NO_REAL -> R.string.fb_quad_no_real
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.QUAD_SOLVED -> R.string.fb_quad_solved
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.INVALID_INPUT -> R.string.fb_invalid_input
            `in`.bluetext.dualcalculator.calc.FeedbackMessage.READY -> R.string.fb_ready
        }
    )
}
