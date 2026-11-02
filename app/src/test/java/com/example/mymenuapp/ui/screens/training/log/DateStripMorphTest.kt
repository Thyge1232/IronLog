package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateStripMorphTest {
    @Test fun firstSeenCompletedDoesNotMorph() =
        assertFalse(shouldMorphCompletion(firstSeenCompleted = true, nowCompleted = true, motionEnabled = true))

    @Test fun falseToTrueMorphs() =
        assertTrue(shouldMorphCompletion(firstSeenCompleted = false, nowCompleted = true, motionEnabled = true))

    @Test fun motionDisabledSkipsMorph() =
        assertFalse(shouldMorphCompletion(firstSeenCompleted = false, nowCompleted = true, motionEnabled = false))

    @Test fun notCompletedNeverMorphs() =
        assertFalse(shouldMorphCompletion(firstSeenCompleted = false, nowCompleted = false, motionEnabled = true))
}
