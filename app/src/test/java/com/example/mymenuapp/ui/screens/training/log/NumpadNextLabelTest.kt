package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumpadNextLabelTest {

    @Test
    fun `RPE-feltets Next logger saettet og hedder Log set`() {
        assertEquals("Log set", numpadNextLabel(AdjustType.RPE))
    }

    @Test
    fun `vaegt og reps gaar videre til naeste felt`() {
        assertEquals("Next", numpadNextLabel(AdjustType.WEIGHT))
        assertEquals("Next", numpadNextLabel(AdjustType.REPS))
    }

    // UX-009: kun Cancel kasserer, så afslut-knappen må ikke hedde Close.
    @Test
    fun `numpadens afslut-knap hedder Save fordi den gemmer`() {
        assertEquals("Save", NUMPAD_DONE_LABEL)
    }

    private fun config(type: AdjustType) = numpadConfigFor(
        input = ActiveInputTarget(
            exerciseId = 1L,
            setId = 10L,
            type = type,
            currentValue = "100"
        ),
        echoContext = "Squat · Set 3",
        onKeyPress = {},
        onBackspace = {},
        onContextAdd = {},
        onContextSub = {},
        onNext = {},
        onDone = {},
        onCancel = {}
    )

    // UX-007: fit-testen skal rendere den config, brugeren ser, ikke en privat kopi.
    @Test
    fun `the production weight config carries the pad the lifter sees`() {
        val weight = config(AdjustType.WEIGHT)

        assertEquals(NUMPAD_DONE_LABEL, weight.doneLabel)
        assertEquals("Next", weight.nextLabel)
        assertEquals("KG", weight.echoLabel)
        assertEquals("+2.5", weight.contextStepAdd)
        assertEquals("−2.5", weight.contextStepSub)
        assertEquals("Squat · Set 3", weight.echoContext)
        assertTrue(weight.showNextButton)
        assertTrue(weight.showDoneButton)
        assertTrue(weight.decimalSeparatorEnabled)
    }

    @Test
    fun `reps turn the decimal separator off and RPE's Next logs the set`() {
        val reps = config(AdjustType.REPS)
        val rpe = config(AdjustType.RPE)

        assertFalse(reps.decimalSeparatorEnabled)
        assertEquals("REPS", reps.echoLabel)
        assertEquals("+1", reps.contextStepAdd)
        assertEquals("Log set", rpe.nextLabel)
        assertEquals("RPE", rpe.echoLabel)
        assertEquals("−0.5", rpe.contextStepSub)
    }
}
