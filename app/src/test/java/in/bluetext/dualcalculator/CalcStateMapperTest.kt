package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculationRow
import `in`.bluetext.dualcalculator.model.CalculatorSession
import `in`.bluetext.dualcalculator.ui.CalcStateMapper
import `in`.bluetext.dualcalculator.ui.SessionSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class CalcStateMapperTest {

    private fun baseState(): AppState = AppState(
        sessions = mutableListOf(
            CalculatorSession(
                id = "s1",
                name = "Calc 1",
                rows = mutableListOf(CalculationRow("1+1", "2")),
                currentInput = "5+5"
            ),
            CalculatorSession(
                id = "s2",
                name = "Calc 2",
                rows = mutableListOf(CalculationRow("2*3", "6")),
                currentInput = ""
            )
        ),
        primarySessionId = "s2",
        secondarySessionId = "s1",
        isDualMode = null,
        variables = linkedMapOf("A" to "10", "B" to "20")
    )

    @Test
    fun emptyStorageFallsBackToSingleEmptyCalc1() {
        val empty = AppState(
            sessions = mutableListOf(),
            primarySessionId = "",
            secondarySessionId = "",
            isDualMode = null,
            variables = linkedMapOf()
        )
        val mapped = CalcStateMapper.fromAppState(empty)
        assertEquals(1, mapped.sessions.size)
        assertEquals("Calc 1", mapped.sessions[0].label)
        assertEquals("", mapped.sessions[0].currentInput)
        assertEquals("0", mapped.sessions[0].result)
        assertEquals(0, mapped.activeIndex)
    }

    @Test
    fun roundTripPreservesSessionsVariablesAndActiveIndex() {
        val state = baseState()
        val mapped = CalcStateMapper.fromAppState(state)
        assertEquals(2, mapped.sessions.size)
        assertEquals("s1", mapped.sessions[0].uuid)
        assertEquals("5+5", mapped.sessions[0].currentInput)
        assertEquals("10", mapped.sessions[0].result)
        assertEquals(1, mapped.activeIndex)
        assertEquals(listOf("A" to "10", "B" to "20"), mapped.variables)
    }

    @Test
    fun addRenameAndCloseSessionsKeepHistoryUntouched() {
        val state = baseState()
        val updated = listOf(
            SessionSnapshot("s1", "Budget", "5+5+2", "12"),
            SessionSnapshot("s3", "Calc 3", "9", "9")
        )
        CalcStateMapper.applyToAppState(state, updated, listOf("A" to "10", "C" to "7"), activeIndex = 1)
        assertEquals(2, state.sessions.size)
        assertEquals("Budget", state.sessions[0].name)
        assertEquals("5+5+2", state.sessions[0].currentInput)
        assertEquals(listOf(CalculationRow("1+1", "2")), state.sessions[0].rows)
        assertEquals("s3", state.primarySessionId)
        assertEquals(linkedMapOf("A" to "10", "C" to "7"), state.variables)
    }
}
