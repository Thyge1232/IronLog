package com.example.mymenuapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.nav.RestTimerBar
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class RestTimerBarTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RestTimerBar(
                        secondsRemaining = 102,
                        selectedDuration = 150,
                        onPresetSelected = {},
                        onAdd30 = {},
                        onSkip = {}
                    )
                }
            }
        }
    }

    @Test
    fun `tidsknappen og plus 30 har samme hoejde og er klikbare`() {
        show()

        val time = compose.onNodeWithText("2:30 ▾").assertHeightIsAtLeast(56.dp).assertHasClickAction()
        val plus = compose.onNodeWithText("+30").assertHeightIsAtLeast(56.dp).assertHasClickAction()

        assertEquals(
            "Tidsknappen og +30 skal have samme hoejde (DESIGN.md:278)",
            time.fetchSemanticsNode().size.height,
            plus.fetchSemanticsNode().size.height
        )
    }

    @Test
    fun `Skip er stadig en knap paa DESIGN-hoejde`() {
        show()

        compose.onNodeWithText("Skip").assertHeightIsAtLeast(56.dp).assertHasClickAction()
    }

    // R7:LOGIC-001: +30 must extend the total the bar counts from, or the progress is measured
    // against the old length while the service keeps counting.
    @Test
    fun `plus 30 haever den totale hviletid`() {
        show()
        compose.onNodeWithText("2:30 ▾").assertExists()

        compose.onNodeWithText("+30").performClick()

        compose.onNodeWithText("3:00 ▾").assertExists()
    }

    // +30 pressed 30 s before the end of a 2:00 rest leaves exactly 2:00 on the clock. That is
    // not a restart, so the total must keep the added 30 s instead of snapping back to the preset.
    @Test
    fun `plus 30 paa preset-graensen nulstiller ikke totalen`() {
        var remaining by mutableStateOf(90)
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RestTimerBar(
                        secondsRemaining = remaining,
                        selectedDuration = 120,
                        onPresetSelected = {},
                        onAdd30 = { remaining += 30 },
                        onSkip = {}
                    )
                }
            }
        }

        compose.onNodeWithText("2:00 ▾").assertExists()

        compose.onNodeWithText("+30").performClick()

        compose.onNodeWithText("2:30 ▾").assertExists()
    }

    @Test
    fun `tap paa tiden aabner preset-menuen med 2_30 og Custom stepper`() {
        var picked = 0
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RestTimerBar(
                        secondsRemaining = 102,
                        selectedDuration = 150,
                        onPresetSelected = { picked = it },
                        onAdd30 = {},
                        onSkip = {}
                    )
                }
            }
        }

        compose.onNodeWithText("1:42", useUnmergedTree = true).performClick()
        compose.onNodeWithText("2:30").assertExists()
        compose.onNodeWithText("Custom").performClick()
        compose.onNodeWithContentDescription("Increase custom rest").performClick()
        compose.onNodeWithText("Set").performClick()
        assertEquals(165, picked)
    }
}
