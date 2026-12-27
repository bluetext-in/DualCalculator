package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import `in`.bluetext.dualcalculator.data.CalculatorStorage
import `in`.bluetext.dualcalculator.databinding.ActivityVariablesBinding
import `in`.bluetext.dualcalculator.model.AppState

class VariablesActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CURRENT_VALUE = "extra_current_value"
        const val EXTRA_INSERT_VALUE = "extra_insert_value"
        private val DEFAULT_VARS = listOf("A", "B", "C", "D")
        private val RESERVED_NAMES = setOf("sin", "cos", "tan", "log", "ln", "sqrt", "pi", "e")
    }

    private lateinit var binding: ActivityVariablesBinding
    private lateinit var storage: CalculatorStorage
    private lateinit var state: AppState
    private var currentResult: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVariablesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        storage = CalculatorStorage(this)
        state = storage.load()
        currentResult = intent.getStringExtra(EXTRA_CURRENT_VALUE)?.takeIf { it.isNotBlank() }

        binding.tvCurrentResult.text = if (currentResult != null) {
            getString(R.string.current_result_value, currentResult)
        } else {
            getString(R.string.current_result_empty)
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddVariable.setOnClickListener { showAddVariableDialog() }

        renderVariables()
    }

    private fun saveAndRefresh() {
        storage.save(state)
        renderVariables()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun renderVariables() {
        val container = binding.variablesContainer
        container.removeAllViews()

        val allKeys = (DEFAULT_VARS + state.variables.keys.filter { it !in DEFAULT_VARS }).distinct()
        for (key in allKeys) {
            val isDefault = key in DEFAULT_VARS
            val value = state.variables[key]

            val card = MaterialCardView(this).apply {
                radius = dp(20).toFloat()
                strokeWidth = dp(1)
                cardElevation = 0f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }

            val inner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvKey = TextView(this).apply {
                text = if (isDefault) getString(R.string.var_preset_label, key) else key
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvVal = TextView(this).apply {
                text = value ?: getString(R.string.var_empty)
                textSize = 18f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            topRow.addView(tvKey)
            topRow.addView(tvVal)
            inner.addView(topRow)

            val note = state.variableNotes[key]
            if (!note.isNullOrBlank()) {
                inner.addView(TextView(this).apply {
                    text = note
                    textSize = 12f
                    setPadding(0, dp(4), 0, 0)
                })
            }

            val actionsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
            }

            if (currentResult != null) {
                actionsRow.addView(makeActionButton(getString(R.string.var_action_store)) {
                    state.variables[key] = currentResult!!
                    Toast.makeText(this, getString(R.string.var_stored_toast, currentResult, key), Toast.LENGTH_SHORT).show()
                    saveAndRefresh()
                })
            }

            actionsRow.addView(makeActionButton(getString(R.string.var_action_edit)) {
                showEditVariableDialog(key, value.orEmpty())
            })

            if (!value.isNullOrBlank()) {
                actionsRow.addView(makeActionButton(getString(R.string.var_action_copy)) {
                    val cb = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText(key, value))
                    Toast.makeText(this, getString(R.string.var_copied_toast, key, value), Toast.LENGTH_SHORT).show()
                })
                actionsRow.addView(makeActionButton(getString(R.string.var_action_insert), filled = true) {
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_INSERT_VALUE, key))
                    finish()
                })
            }

            if (!isDefault) {
                actionsRow.addView(makeActionButton(getString(R.string.var_action_delete)) {
                    MaterialAlertDialogBuilder(this)
                        .setTitle(getString(R.string.var_delete_title, key))
                        .setPositiveButton(R.string.var_action_delete) { _, _ ->
                            state.variables.remove(key)
                            state.variableNotes.remove(key)
                            saveAndRefresh()
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                })
            }

            inner.addView(actionsRow)
            card.addView(inner)
            container.addView(card)
        }
    }

    private fun makeActionButton(label: String, filled: Boolean = false, onClick: () -> Unit): MaterialButton {
        val attr = if (filled) {
            com.google.android.material.R.attr.materialButtonStyle
        } else {
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        }
        return MaterialButton(this, null, attr).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            cornerRadius = dp(16)
            setPadding(dp(10), 0, dp(10), 0)
            minHeight = dp(40)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
            setOnClickListener { onClick() }
        }
    }

    private fun showEditVariableDialog(key: String, current: String) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), 0)
        }
        val et = EditText(this).apply {
            setText(current)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            hint = getString(R.string.var_numeric_hint)
        }
        val etNote = EditText(this).apply {
            setText(state.variableNotes[key].orEmpty())
            inputType = InputType.TYPE_CLASS_TEXT
            hint = getString(R.string.var_note_hint)
        }
        layout.addView(et)
        layout.addView(etNote)
        val dlg = MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.edit_var_title, key))
            .setView(layout)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .create()
        dlg.show()
        dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val v = et.text.toString().trim()
            if (v.isNotEmpty() && v.toDoubleOrNull() == null) {
                Toast.makeText(this, R.string.var_invalid_number, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val n = etNote.text.toString().trim()
            if (v.isEmpty()) state.variables.remove(key) else state.variables[key] = v
            if (n.isEmpty()) state.variableNotes.remove(key) else state.variableNotes[key] = n
            saveAndRefresh()
            dlg.dismiss()
        }
    }

    private fun showAddVariableDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), 0)
        }
        val etName = EditText(this).apply { hint = getString(R.string.var_name_hint) }
        val etVal = EditText(this).apply {
            hint = getString(R.string.var_numeric_hint)
            setText(currentResult.orEmpty())
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        }
        val etNote = EditText(this).apply {
            hint = getString(R.string.var_note_hint)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        layout.addView(etName)
        layout.addView(etVal)
        layout.addView(etNote)

        val dlg = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.new_var_title)
            .setView(layout)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .create()
        dlg.show()
        dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = etName.text.toString().trim()
            val valStr = etVal.text.toString().trim()
            val noteStr = etNote.text.toString().trim()
            if (name.isEmpty() || !name[0].isLetter() || !name.all { it.isLetterOrDigit() || it == '_' }) {
                Toast.makeText(this, R.string.var_invalid_name, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (name.lowercase() in RESERVED_NAMES) {
                Toast.makeText(this, getString(R.string.var_reserved_name, name), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (valStr.isEmpty() || valStr.toDoubleOrNull() == null) {
                Toast.makeText(this, R.string.var_invalid_number, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            state.variables[name] = valStr
            if (noteStr.isEmpty()) state.variableNotes.remove(name) else state.variableNotes[name] = noteStr
            saveAndRefresh()
            dlg.dismiss()
        }
    }
}
