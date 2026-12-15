package `in`.bluetext.dualcalculator.data

import android.content.Context
import androidx.core.content.edit
import `in`.bluetext.dualcalculator.model.AppSettings
import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculationRow
import `in`.bluetext.dualcalculator.model.CalculatorSession
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CalculatorStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppState {
        val raw = prefs.getString(KEY_STATE, null)
        if (raw.isNullOrBlank()) return defaultState()

        return try {
            val root = JSONObject(raw)
            val sessionsJson = root.optJSONArray("sessions") ?: JSONArray()
            val sessions = mutableListOf<CalculatorSession>()
            for (i in 0 until sessionsJson.length()) {
                val obj = sessionsJson.getJSONObject(i)
                val rowsJson = obj.optJSONArray("rows") ?: JSONArray()
                val rows = mutableListOf<CalculationRow>()
                for (j in 0 until rowsJson.length()) {
                    val r = rowsJson.getJSONObject(j)
                    rows.add(CalculationRow(r.getString("expr"), r.getString("res")))
                }
                sessions.add(
                    CalculatorSession(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        rows = rows,
                        currentInput = obj.optString("input", ""),
                        justEvaluated = obj.optBoolean("justEvaluated", false)
                    )
                )
            }
            if (sessions.isEmpty()) return defaultState()

            val varsJson = root.optJSONObject("variables") ?: JSONObject()
            val variables = defaultVariableSlots()
            val keys = varsJson.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                variables[k] = varsJson.optString(k, "")
            }

            val notesJson = root.optJSONObject("variableNotes") ?: JSONObject()
            val notes = LinkedHashMap<String, String>()
            val nKeys = notesJson.keys()
            while (nKeys.hasNext()) {
                val k = nKeys.next()
                notes[k] = notesJson.optString(k, "")
            }

            val settingsJson = root.optJSONObject("settings") ?: JSONObject()
            val settings = AppSettings(
                themeMode = settingsJson.optString("themeMode", "system"),
                accentTheme = settingsJson.optString("accentTheme", "teal"),
                largeKeypad = settingsJson.optBoolean("largeKeypad", false),
                highContrastFocus = settingsJson.optBoolean("highContrastFocus", true),
                hapticFeedback = settingsJson.optBoolean("hapticFeedback", true),
                soundFeedback = settingsJson.optBoolean("soundFeedback", true),
                scientificMode = settingsJson.optBoolean("scientificMode", false)
            )

            val primaryId = root.optString("primarySessionId", sessions.first().id)
                .takeIf { id -> sessions.any { it.id == id } } ?: sessions.first().id
            val fallbackSecondary = sessions.getOrNull(1)?.id ?: sessions.first().id
            val secondaryId = root.optString("secondarySessionId", fallbackSecondary)
                .takeIf { id -> sessions.any { it.id == id } } ?: fallbackSecondary

            val isDualMode = if (root.has("isDualMode") && !root.isNull("isDualMode")) {
                root.getBoolean("isDualMode")
            } else {
                null
            }

            AppState(
                sessions = sessions,
                primarySessionId = primaryId,
                secondarySessionId = secondaryId,
                isDualMode = isDualMode,
                variables = variables,
                variableNotes = notes,
                settings = settings
            )
        } catch (_: Exception) {
            defaultState()
        }
    }

    fun save(state: AppState) {
        val root = JSONObject()
        val sessionsArr = JSONArray()
        for (session in state.sessions) {
            val sObj = JSONObject()
            sObj.put("id", session.id)
            sObj.put("name", session.name)
            sObj.put("input", session.currentInput)
            sObj.put("justEvaluated", session.justEvaluated)
            val rowsArr = JSONArray()
            for (row in session.rows) {
                val rObj = JSONObject()
                rObj.put("expr", row.expression)
                rObj.put("res", row.result)
                rowsArr.put(rObj)
            }
            sObj.put("rows", rowsArr)
            sessionsArr.put(sObj)
        }
        root.put("sessions", sessionsArr)
        root.put("primarySessionId", state.primarySessionId)
        root.put("secondarySessionId", state.secondarySessionId)
        if (state.isDualMode != null) {
            root.put("isDualMode", state.isDualMode)
        } else {
            root.put("isDualMode", JSONObject.NULL)
        }

        val varsObj = JSONObject()
        for ((k, v) in state.variables) {
            varsObj.put(k, v)
        }
        root.put("variables", varsObj)

        val notesObj = JSONObject()
        for ((k, v) in state.variableNotes) {
            notesObj.put(k, v)
        }
        root.put("variableNotes", notesObj)

        val settingsObj = JSONObject().apply {
            put("themeMode", state.settings.themeMode)
            put("accentTheme", state.settings.accentTheme)
            put("largeKeypad", state.settings.largeKeypad)
            put("highContrastFocus", state.settings.highContrastFocus)
            put("hapticFeedback", state.settings.hapticFeedback)
            put("soundFeedback", state.settings.soundFeedback)
            put("scientificMode", state.settings.scientificMode)
        }
        root.put("settings", settingsObj)

        prefs.edit { putString(KEY_STATE, root.toString()) }
    }

    private fun defaultState(): AppState {
        val s1 = CalculatorSession(id = UUID.randomUUID().toString(), name = "Calc 1")
        val s2 = CalculatorSession(id = UUID.randomUUID().toString(), name = "Calc 2")
        return AppState(
            sessions = mutableListOf(s1, s2),
            primarySessionId = s1.id,
            secondarySessionId = s2.id,
            isDualMode = null,
            variables = defaultVariableSlots(),
            variableNotes = linkedMapOf()
        )
    }

    companion object {
        private const val PREFS_NAME = "dual_calculator_prefs"
        private const val KEY_STATE = "app_state_v1"

        val DEFAULT_VAR_KEYS = listOf("A", "B", "C", "D")

        fun defaultVariableSlots(): LinkedHashMap<String, String> {
            return linkedMapOf("A" to "", "B" to "", "C" to "", "D" to "")
        }
    }
}
