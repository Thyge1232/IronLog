package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** K3:STATE-02 and R7:LOGIC-016: the pager anchor and open cards survive process death. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkoutCalendarSaveableTest {

    @get:Rule
    val compose = createComposeRule()

    // K3:STATE-02
    @Test
    fun `the pager anchor keeps the day it opened on after process death`() {
        val tester = StateRestorationTester(compose)
        val openedOn = LocalDate.of(2026, 3, 4)
        var today by mutableStateOf(openedOn)
        lateinit var anchor: LocalDate

        tester.setContent { anchor = rememberAnchorDate(today) }
        compose.runOnIdle { today = openedOn.plusDays(1) }
        tester.emulateSavedInstanceStateRestore()

        compose.runOnIdle { assertEquals(openedOn, anchor) }
    }

    // R7:LOGIC-016
    @Test
    fun `open exercise cards survive process death`() {
        val tester = StateRestorationTester(compose)
        lateinit var states: SnapshotStateMap<String, Boolean>

        tester.setContent { states = rememberExpandedStates() }
        compose.runOnIdle { states["ex-1"] = true }
        tester.emulateSavedInstanceStateRestore()

        compose.runOnIdle { assertEquals(true, states["ex-1"]) }
    }
}
