package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumpadNextLabelTest {

    @Test
    fun `Next button keeps arrow label across weight reps and RPE`() {
        assertEquals("Next →", numpadNextLabel(AdjustType.WEIGHT))
        assertEquals("Next →", numpadNextLabel(AdjustType.REPS))
        assertEquals("Next →", numpadNextLabel(AdjustType.RPE))
    }

    @Test
    fun `done label adapts to set completion and future date`() {
        assertEquals("Log ✓", numpadDoneLabel(canQuickLog = true))
        assertEquals("Update", numpadDoneLabel(canQuickLog = false))
    }

    private fun config(
        type: AdjustType,
        isSetCompleted: Boolean = false,
        pageIsFuture: Boolean = false,
        isFirstKeystroke: Boolean = false
    ) = numpadConfigFor(
        input = ActiveInputTarget(
            exerciseId = 1L,
            setId = 10L,
            type = type,
            currentValue = "100",
            isFirstKeystroke = isFirstKeystroke
        ),
        echoContext = "Squat · Set 3",
        onKeyPress = {},
        onBackspace = {},
        onContextAdd = {},
        onContextSub = {},
        onNext = {},
        onDone = {},
        onCancel = {},
        isSetCompleted = isSetCompleted,
        pageIsFuture = pageIsFuture
    )

    // UX-007: fit-testen skal rendere den config, brugeren ser, ikke en privat kopi.
    @Test
    fun `the production weight config carries the pad the lifter sees`() {
        val weight = config(AdjustType.WEIGHT, isFirstKeystroke = true)

        assertEquals("Log ✓", weight.doneLabel)
        assertEquals("Next →", weight.nextLabel)
        assertEquals("KG", weight.echoLabel)
        assertEquals("+2.5", weight.contextStepAdd)
        assertEquals("−2.5", weight.contextStepSub)
        assertEquals("Squat · Set 3", weight.echoContext)
        assertTrue(weight.isValueSelected)
        assertTrue(weight.showNextButton)
        assertTrue(weight.showDoneButton)
        assertTrue(weight.decimalSeparatorEnabled)
    }

    @Test
    fun `completed set and future date switch primary button to Update`() {
        assertEquals("Update", config(AdjustType.WEIGHT, isSetCompleted = true).doneLabel)
        assertEquals("Update", config(AdjustType.WEIGHT, pageIsFuture = true).doneLabel)
    }

    @Test
    fun `reps turn the decimal separator off and RPE keeps Next arrow`() {
        val reps = config(AdjustType.REPS)
        val rpe = config(AdjustType.RPE)

        assertFalse(reps.decimalSeparatorEnabled)
        assertEquals("REPS", reps.echoLabel)
        assertEquals("+1", reps.contextStepAdd)
        assertEquals("Next →", rpe.nextLabel)
        assertEquals("RPE", rpe.echoLabel)
        assertEquals("−0.5", rpe.contextStepSub)
    }
}
