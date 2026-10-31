package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.components.SetStatus
import com.example.mymenuapp.ui.components.shouldDrawTick
import com.example.mymenuapp.ui.components.statusMorph
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrBadgeAnimationTest {
    @Test
    fun firstTrueTransitionAnimates() {
        assertTrue(shouldAnimatePrBadge(initiallyPr = false, isPr = true, motionEnabled = true))
    }

    @Test
    fun alreadyTrueOnFirstCompositionDoesNotAnimate() {
        assertFalse(shouldAnimatePrBadge(initiallyPr = true, isPr = true, motionEnabled = true))
    }

    @Test
    fun noPrOrNoMotionDoesNotAnimate() {
        assertFalse(shouldAnimatePrBadge(initiallyPr = false, isPr = false, motionEnabled = true))
        assertFalse(shouldAnimatePrBadge(initiallyPr = false, isPr = true, motionEnabled = false))
    }

    @Test
    fun tickDrawsOnlyWhenEnteringDoneWithMotion() {
        val toDone = statusMorph(SetStatus.Active, SetStatus.Done, true)!!
        assertTrue(shouldDrawTick(toDone, motionEnabled = true))
        assertFalse(shouldDrawTick(toDone, motionEnabled = false))
        assertFalse(shouldDrawTick(statusMorph(SetStatus.Done, SetStatus.Planned, true)!!, true))
        assertFalse(shouldDrawTick(statusMorph(SetStatus.Active, SetStatus.Done, false)!!, true))
    }
}
