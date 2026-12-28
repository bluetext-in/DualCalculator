package `in`.bluetext.dualcalculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import `in`.bluetext.dualcalculator.R
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator.EvalResult
import `in`.bluetext.dualcalculator.databinding.ItemCalcRowBinding
import `in`.bluetext.dualcalculator.databinding.ViewCalculatorPaneBinding
import `in`.bluetext.dualcalculator.model.CalculationRow
import `in`.bluetext.dualcalculator.model.CalculatorSession
import java.math.BigDecimal

class CalculatorPaneController(
    private val binding: ViewCalculatorPaneBinding,
    private val variableLookup: () -> Map<String, BigDecimal>,
    private val onActivated: () -> Unit,
    private val onStateChanged: () -> Unit,
    private val onSessionHeaderClicked: (CalculatorSession) -> Unit,
    private val onSaveToVarClick: (String) -> Unit
) {

    private var session: CalculatorSession? = null
    private var currentAccent: AccentColors = ThemePalette.get(binding.root.context, "teal")
    private var isActivePane = true
    private var isUpdatingExpression = false

    private val adapter = HistoryAdapter(
        onRowClick = { row ->
            onActivated()
            appendToken(row.result)
        },
        onRowLongClick = { row ->
            onActivated()
            val ctx = binding.root.context
            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Calculation", "${row.expression} = ${row.result}"))
            Toast.makeText(ctx, "Copied ${row.result}", Toast.LENGTH_SHORT).show()
        }
    )

    init {
        binding.tvExpression.showSoftInputOnFocus = false
        binding.tvExpression.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) {
                if (isUpdatingExpression) return
                val current = session ?: return
                val text = s?.toString() ?: ""
                if (current.currentInput != text) {
                    android.util.Log.d("SwipeTrack", "TextWatcher [${current.name}]: '${current.currentInput}' -> '$text'")
                    current.currentInput = text
                    current.justEvaluated = false
                    updatePreviewOnly(current)
                    onStateChanged()
                }
            }
        })
        binding.paneRoot.setOnClickListener { onActivated() }
        binding.displayArea.setOnClickListener { onActivated() }
        binding.tvSessionName.setOnClickListener {
            onActivated()
            session?.let(onSessionHeaderClicked)
        }
        binding.tvSessionSum.setOnClickListener {
            onActivated()
            val sumText = computeSessionSum() ?: return@setOnClickListener
            insertValue(sumText)
        }
        binding.btnClearRows.setOnClickListener {
            onActivated()
            clearRows()
        }
        binding.btnSaveToVar.setOnClickListener {
            onActivated()
            val value = currentValueForStore() ?: return@setOnClickListener
            onSaveToVarClick(value)
        }

        val digitAndOpButtons = listOf(
            binding.btn0 to "0",
            binding.btn1 to "1",
            binding.btn2 to "2",
            binding.btn3 to "3",
            binding.btn4 to "4",
            binding.btn5 to "5",
            binding.btn6 to "6",
            binding.btn7 to "7",
            binding.btn8 to "8",
            binding.btn9 to "9",
            binding.btnDot to ".",
            binding.btnPlus to "+",
            binding.btnMinus to "-",
            binding.btnMultiply to "×",
            binding.btnDivide to "÷",
            binding.btnPercent to "%"
        )
        for ((button, token) in digitAndOpButtons) {
            button.setOnClickListener {
                onActivated()
                appendToken(token)
            }
        }

        binding.btnParen.setOnClickListener {
            onActivated()
            insertSmartParen()
        }
        binding.btnBackspace.setOnClickListener {
            onActivated()
            backspace()
        }
        binding.btnClear.setOnClickListener {
            onActivated()
            clearInput()
        }
        binding.btnClear.setOnLongClickListener {
            onActivated()
            clearAll()
            true
        }
        binding.btnEquals.setOnClickListener {
            onActivated()
            evaluateAndCommit()
        }

        installFocusActivation(binding.paneRoot)
    }

    private fun installFocusActivation(view: View) {
        if (view.isFocusable) {
            val prev = view.onFocusChangeListener
            view.setOnFocusChangeListener { v, hasFocus ->
                prev?.onFocusChange(v, hasFocus)
                if (hasFocus) onActivated()
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                installFocusActivation(view.getChildAt(i))
            }
        }
    }

    fun applyAccent(accent: AccentColors) {
        currentAccent = accent
        binding.tvSessionName.setTextColor(accent.primary)
        binding.btnSaveToVar.setTextColor(accent.primary)

        binding.btnEquals.backgroundTintList = ColorStateList.valueOf(accent.primary)
        binding.btnEquals.setTextColor(accent.onPrimary)

        val opButtons = listOf(
            binding.btnParen, binding.btnPercent, binding.btnDivide,
            binding.btnMultiply, binding.btnMinus, binding.btnPlus
        )
        val softTint = ColorStateList.valueOf(accent.softBg)
        for (btn in opButtons) {
            btn.backgroundTintList = softTint
            btn.setTextColor(accent.softText)
        }
        setActive(isActivePane)
        session?.let { updatePreviewOnly(it) }
    }

    fun bindSession(newSession: CalculatorSession) {
        android.util.Log.d("SwipeTrack", "bindSession: '${session?.name}'('${session?.currentInput}') -> '${newSession.name}'('${newSession.currentInput}')")
        session = newSession
        refreshUi(scrollToBottom = true)
    }

    fun setBorderless() {
        binding.paneRoot.background = null
    }

    fun setActive(active: Boolean) {
        isActivePane = active
        val ctx = binding.root.context
        val density = ctx.resources.displayMetrics.density
        if (active) {
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f * density
                setColor(ContextCompat.getColor(ctx, R.color.pane_bg))
                setStroke((2f * density).toInt(), currentAccent.primary)
            }
            binding.paneRoot.background = bg
        } else {
            binding.paneRoot.setBackgroundResource(R.drawable.bg_pane_inactive)
        }
    }

    fun setKeypadVisible(visible: Boolean) {
        binding.keypadContainer.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun setKeypadLarge(large: Boolean) {
        val lp = binding.keypadContainer.layoutParams as LinearLayout.LayoutParams
        lp.weight = if (large) 2.55f else 2.1f
        binding.keypadContainer.layoutParams = lp
    }

    fun refreshPreview() {
        val current = session ?: return
        updatePreviewOnly(current)
    }

    private fun cursorIndex(textLength: Int): Int {
        val sel = binding.tvExpression.selectionStart
        return if (sel in 0..textLength) sel else textLength
    }

    fun appendToken(token: String) {
        val current = session ?: return
        val isOperator = token in setOf("+", "-", "×", "÷", "*", "/", "%", "^")
        val newCursor: Int

        if (current.justEvaluated) {
            current.currentInput = if (isOperator) {
                current.currentInput + token
            } else {
                token
            }
            current.justEvaluated = false
            newCursor = current.currentInput.length
        } else {
            val normalized = token.replace('*', '×').replace('/', '÷')
            if (current.currentInput.length + normalized.length <= 200) {
                val idx = cursorIndex(current.currentInput.length)
                current.currentInput = current.currentInput.substring(0, idx) +
                    normalized +
                    current.currentInput.substring(idx)
                newCursor = idx + normalized.length
            } else {
                Toast.makeText(binding.root.context, "Max 200 characters", Toast.LENGTH_SHORT).show()
                return
            }
        }
        refreshUi(scrollToBottom = false, targetCursor = newCursor)
        onStateChanged()
    }

    fun insertValue(value: String) {
        val current = session ?: return
        if (current.justEvaluated || current.currentInput.isEmpty()) {
            current.currentInput = value
            current.justEvaluated = false
            refreshUi(scrollToBottom = false, targetCursor = value.length)
            onStateChanged()
            return
        }
        val idx = cursorIndex(current.currentInput.length)
        val prev = if (idx > 0) current.currentInput[idx - 1] else null
        val toInsert = if (prev != null && (prev.isLetterOrDigit() || prev == '_' || prev == ')' || prev == '%')) {
            "×$value"
        } else {
            value
        }
        if (current.currentInput.length + toInsert.length <= 200) {
            current.currentInput = current.currentInput.substring(0, idx) +
                toInsert +
                current.currentInput.substring(idx)
            refreshUi(scrollToBottom = false, targetCursor = idx + toInsert.length)
            onStateChanged()
        }
    }

    fun insertVariable(varName: String) {
        insertValue(varName)
    }

    fun insertSmartParen() {
        val current = session ?: return
        if (current.justEvaluated) {
            current.currentInput = "("
            current.justEvaluated = false
            refreshUi(scrollToBottom = false, targetCursor = 1)
            onStateChanged()
            return
        }
        val idx = cursorIndex(current.currentInput.length)
        val before = current.currentInput.substring(0, idx)
        val openCount = before.count { it == '(' }
        val closeCount = before.count { it == ')' }
        val last = before.trimEnd().lastOrNull()
        val canClose = openCount > closeCount &&
            last != null &&
            (last.isLetterOrDigit() || last == '_' || last == ')' || last == '%')
        val paren = if (canClose) ")" else "("
        if (current.currentInput.length + 1 <= 200) {
            current.currentInput = before + paren + current.currentInput.substring(idx)
            refreshUi(scrollToBottom = false, targetCursor = idx + 1)
            onStateChanged()
        }
    }

    fun backspace() {
        val current = session ?: return
        if (current.currentInput.isNotEmpty()) {
            val idx = cursorIndex(current.currentInput.length)
            if (idx > 0) {
                current.currentInput = current.currentInput.removeRange(idx - 1, idx)
                current.justEvaluated = false
                refreshUi(scrollToBottom = false, targetCursor = idx - 1)
                onStateChanged()
            }
        }
    }

    fun clearInput() {
        val current = session ?: return
        current.currentInput = ""
        current.justEvaluated = false
        refreshUi(scrollToBottom = false)
        onStateChanged()
    }

    fun clearRows() {
        val current = session ?: return
        current.rows.clear()
        refreshUi(scrollToBottom = false)
        onStateChanged()
    }

    fun clearAll() {
        val current = session ?: return
        current.currentInput = ""
        current.justEvaluated = false
        current.rows.clear()
        refreshUi(scrollToBottom = false)
        onStateChanged()
    }

    fun evaluateAndCommit() {
        val current = session ?: return
        val expr = current.currentInput.trim()
        if (expr.isEmpty()) return

        when (val res = ExpressionEvaluator.evaluate(expr, variableLookup())) {
            is EvalResult.Success -> {
                val avoidDuplicateRow = current.rows.lastOrNull()?.let { it.expression == expr && it.result == res.formatted } == true
                if (!avoidDuplicateRow) {
                    current.rows.add(CalculationRow(expr, res.formatted))
                }
                current.currentInput = if (expr.startsWith("(") && expr.endsWith(")")) expr else "($expr)"
                current.justEvaluated = false
                refreshUi(scrollToBottom = true)
                onStateChanged()
            }
            is EvalResult.Error -> {
                binding.tvPreview.text = res.message
                binding.tvPreview.setTextColor(ContextCompat.getColor(binding.root.context, R.color.text_error))
            }
        }
    }

    fun currentValueForStore(): String? {
        val current = session ?: return null
        val expr = current.currentInput.trim()
        if (expr.isNotEmpty()) {
            val eval = ExpressionEvaluator.evaluate(expr, variableLookup())
            if (eval is EvalResult.Success) return eval.formatted
        }
        return current.rows.lastOrNull()?.result
    }

    private fun computeSessionSum(): String? {
        val current = session ?: return null
        if (current.rows.isEmpty()) return null
        var total = BigDecimal.ZERO
        for (row in current.rows) {
            val num = row.result.toBigDecimalOrNull() ?: continue
            total = total.add(num)
        }
        return ExpressionEvaluator.formatDecimal(total)
    }

    @android.annotation.SuppressLint("SetTextI18n")
    private fun refreshUi(scrollToBottom: Boolean, targetCursor: Int = -1) {
        val current = session ?: return
        binding.tvSessionName.text = current.name

        val sum = computeSessionSum()
        if (sum != null) {
            binding.tvSessionSum.visibility = View.VISIBLE
            binding.tvSessionSum.text = "Σ $sum"
        } else {
            binding.tvSessionSum.visibility = View.GONE
        }

        binding.btnClearRows.visibility = if (current.rows.isNotEmpty()) View.VISIBLE else View.GONE

        val len = current.currentInput.length
        binding.tvExpression.textSize = when {
            len <= 10 -> 48f
            len <= 22 -> 34f
            len <= 34 -> 26f
            else -> 21f
        }
        isUpdatingExpression = true
        binding.tvExpression.setText(colorizeExpression(current.currentInput))
        val safeCursor = if (targetCursor in 0..len) targetCursor else len
        binding.tvExpression.setSelection(safeCursor)
        isUpdatingExpression = false
        binding.svExpression.post {
            binding.svExpression.fullScroll(View.FOCUS_DOWN)
        }
        updatePreviewOnly(current)
    }

    private fun colorizeExpression(expr: String): CharSequence {
        if (expr.isEmpty()) return ""
        val sb = android.text.SpannableStringBuilder(expr)
        for (i in expr.indices) {
            val color = when (expr[i]) {
                '+' -> 0xFF0F766E.toInt()
                '-', '−' -> 0xFFC5221F.toInt()
                '×', '*' -> 0xFF1A73E8.toInt()
                '÷', '/' -> 0xFFB06000.toInt()
                '%', '(', ')' -> 0xFF7B1FA2.toInt()
                else -> continue
            }
            sb.setSpan(
                android.text.style.ForegroundColorSpan(color),
                i,
                i + 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        // Soft tint highlight on each matched ( ... ) group (cleaner than heavy underlines near '-' signs)
        val stack = ArrayDeque<Int>()
        for (i in expr.indices) {
            when (expr[i]) {
                '(' -> stack.addLast(i)
                ')' -> if (stack.isNotEmpty()) {
                    val start = stack.removeLast()
                    sb.setSpan(
                        android.text.style.BackgroundColorSpan(0x14005C55),
                        start,
                        i + 1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }
        return sb
    }

    private fun updatePreviewOnly(current: CalculatorSession) {
        val expr = current.currentInput.trim()
        val ctx = binding.root.context
        val storeVal = currentValueForStore()
        binding.btnSaveToVar.visibility = if (storeVal != null) View.VISIBLE else View.GONE

        if (expr.isEmpty()) {
            binding.tvPreview.text = ""
            binding.tvPreview.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            return
        }
        when (val res = ExpressionEvaluator.evaluate(expr, variableLookup())) {
            is EvalResult.Success -> {
                binding.tvPreview.text = "= ${res.formatted}"
                binding.tvPreview.setTextColor(currentAccent.primary)
            }
            is EvalResult.Error -> {
                binding.tvPreview.text = res.message
                binding.tvPreview.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            }
        }
    }

    private class HistoryAdapter(
        private val onRowClick: (CalculationRow) -> Unit,
        private val onRowLongClick: (CalculationRow) -> Unit
    ) : RecyclerView.Adapter<HistoryAdapter.RowVH>() {

        private var items: List<CalculationRow> = emptyList()

        fun submitList(newItems: List<CalculationRow>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowVH {
            val binding = ItemCalcRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return RowVH(binding)
        }

        override fun onBindViewHolder(holder: RowVH, position: Int) {
            val item = items[position]
            holder.binding.tvRowExpression.text = item.expression
            holder.binding.tvRowResult.text = "= ${item.result}"
            holder.binding.root.setOnClickListener { onRowClick(item) }
            holder.binding.root.setOnLongClickListener {
                onRowLongClick(item)
                true
            }
        }

        override fun getItemCount(): Int = items.size

        class RowVH(val binding: ItemCalcRowBinding) : RecyclerView.ViewHolder(binding.root)
    }
}
