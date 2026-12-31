package `in`.bluetext.dualcalculator

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.MobileAds
import `in`.bluetext.dualcalculator.data.CalculatorStorage
import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculationRow
import `in`.bluetext.dualcalculator.ui.CalcStateMapper
import `in`.bluetext.dualcalculator.ui.CalculatorUiState
import `in`.bluetext.dualcalculator.ui.ComposeCalculatorHost
import `in`.bluetext.dualcalculator.ui.HistoryExportSheet
import `in`.bluetext.dualcalculator.ui.SettingsSheet
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var storage: CalculatorStorage
    private lateinit var state: AppState
    private var saveJob: Job? = null

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = lifecycleScope.launch {
            delay(300L)
            storage.save(state)
        }
    }

    private fun flushSaveNow() {
        saveJob?.cancel()
        saveJob = null
        storage.save(state)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        storage = CalculatorStorage(this)
        state = storage.load()
        applyThemeMode(state.settings.themeMode)

        super.onCreate(savedInstanceState)
        if (!mobileAdsStarted) {
            mobileAdsStarted = true
            lifecycleScope.launch(Dispatchers.IO) {
                MobileAds.initialize(applicationContext) {
                    Log.i("DCAds", "MobileAds initialized")
                }
            }
        }

        val mappedInit = CalcStateMapper.fromAppState(state)
        setContent {
            val showHistorySheet = rememberSaveable { mutableStateOf(false) }
            val showSettingsSheet = rememberSaveable { mutableStateOf(false) }
            val comingSoonLabel = rememberSaveable { mutableStateOf<String?>(null) }
            val insert = rememberSaveable { mutableStateOf<String?>(null) }
            val toolResult = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                // ToolActivity can also persist history before returning (including via Back).
                state = storage.load()
                val data = result.data
                if (result.resultCode == RESULT_OK && data?.getStringExtra(ToolActivity.EXTRA_ACTION) == ToolActivity.ACTION_INSERT) {
                    insert.value = data.getStringExtra(ToolActivity.EXTRA_INSERT_VALUE)
                }
            }

            ComposeCalculatorHost(
                insertValue = insert.value,
                onInserted = { insert.value = null },
                initialState = CalculatorUiState(
                    expression = mappedInit.sessions.getOrNull(mappedInit.activeIndex)?.currentInput.orEmpty(),
                    result = mappedInit.sessions.getOrNull(mappedInit.activeIndex)?.result ?: "0",
                    variables = mappedInit.variables
                ),
                initialSessions = mappedInit.sessions,
                initialVariables = mappedInit.variables,
                initialActiveIndex = mappedInit.activeIndex,
                onStateChanged = { snaps, vars, activeIdx ->
                    CalcStateMapper.applyToAppState(state, snaps, vars, activeIdx)
                    scheduleSave()
                },
                onOpenHistory = { showHistorySheet.value = true },
                onOpenTools = { startActivity(Intent(this, MediaToolsActivity::class.java)) },
                onToolSelected = { toolId ->
                    launchToolRoute(this, toolId, { intent ->
                        flushSaveNow()
                        toolResult.launch(intent.putExtra(ToolActivity.EXTRA_TARGET_SESSION_ID, state.primarySessionId))
                    }) { comingSoonLabel.value = it }
                },
                onOpenGames = { startActivity(Intent(this, GamesActivity::class.java)) },
                onOpenMore = { showSettingsSheet.value = true },
                onOpenVault = { startActivity(Intent(this, VaultActivity::class.java)) },
                onEvaluationCommitted = { sessionUuid, expr, res ->
                    val target = state.sessions.firstOrNull { it.id == sessionUuid }
                        ?: state.sessions.firstOrNull { it.id == state.primarySessionId }
                        ?: state.sessions.firstOrNull()
                    if (target != null) {
                        target.rows.add(CalculationRow(expression = expr, result = res))
                        target.currentInput = ""
                        target.justEvaluated = true
                        scheduleSave()
                    }
                },
                adSlot = { MainBannerAdSlot(this@MainActivity) }
            )

            DualCalcTheme {
                if (showHistorySheet.value) {
                    HistoryExportSheet(
                        state = state,
                        onHistoryChanged = { scheduleSave() },
                        onDismiss = { showHistorySheet.value = false }
                    )
                }
                if (showSettingsSheet.value) {
                    SettingsSheet(
                        state = state,
                        onSettingsUpdated = { scheduleSave() },
                        onThemeModeChanged = { mode -> applyThemeMode(mode) },
                        onDismiss = { showSettingsSheet.value = false }
                    )
                }
                comingSoonLabel.value?.let { label ->
                    AlertDialog(
                        onDismissRequest = { comingSoonLabel.value = null },
                        title = { Text("Coming soon") },
                        text = { Text("$label is not available yet.") },
                        confirmButton = {
                            TextButton(onClick = { comingSoonLabel.value = null }) { Text("OK") }
                        }
                    )
                }
            }
        }
    }

    override fun onStop() {
        flushSaveNow()
        super.onStop()
    }

    override fun onPause() {
        storage.save(state)
        super.onPause()
    }

    private fun applyThemeMode(mode: String) {
        val target = if (mode == "dark") AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (AppCompatDelegate.getDefaultNightMode() != target) {
            AppCompatDelegate.setDefaultNightMode(target)
        }
    }

    companion object {
        @Volatile
        private var mobileAdsStarted = false
    }
}
