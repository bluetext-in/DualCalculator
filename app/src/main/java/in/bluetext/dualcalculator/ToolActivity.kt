package `in`.bluetext.dualcalculator

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.data.CalculatorStorage
import `in`.bluetext.dualcalculator.ui.ToolKind
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

class ToolActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TOOL_NAME = "extra_tool_name"
        const val EXTRA_TARGET_SESSION_ID = "extra_target_session_id"
        const val EXTRA_ACTION = "extra_action"
        const val ACTION_INSERT = "insert"
        const val ACTION_HISTORY = "history"
        const val EXTRA_INSERT_VALUE = "extra_insert_value"
        const val EXTRA_HISTORY_EXPR = "extra_history_expr"
        const val EXTRA_HISTORY_RESULT = "extra_history_result"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val toolName = intent.getStringExtra(EXTRA_TOOL_NAME) ?: ToolKind.GST.name
        val tool = ToolKind.entries.firstOrNull { it.name == toolName } ?: ToolKind.GST
        val targetSessionId = intent.getStringExtra(EXTRA_TARGET_SESSION_ID)
        val hapticEnabled = CalculatorStorage(this).load().settings.hapticFeedback

        setContent {
            DualCalcTheme {
                ToolCalculatorScreen(
                    tool = tool,
                    hapticEnabled = hapticEnabled,
                    onBack = { finish() },
                    onInsertToCalc = { value ->
                        setResult(
                            RESULT_OK,
                            Intent()
                                .putExtra(EXTRA_ACTION, ACTION_INSERT)
                                .putExtra(EXTRA_INSERT_VALUE, value)
                        )
                        finish()
                    },
                    onSaveHistory = { expr, result ->
                        val storage = CalculatorStorage(this)
                        val appState = storage.load()
                        val saved = ToolMath.addHistoryRow(appState, targetSessionId, expr, result)
                        if (saved) storage.save(appState)
                        saved
                    }
                )
            }
        }
    }
}
