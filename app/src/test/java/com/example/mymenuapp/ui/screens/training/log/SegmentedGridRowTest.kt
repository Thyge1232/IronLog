package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * PSM-14: the two things `PostWorkoutSurveyDialog` promises about its scales that nothing could
 * fail on until now.
 *
 * Round 1 closed PSM-02 and half of PSM-03 in code and left both open in the record, on the
 * stated grounds that "a Compose UI test would need `connectedAndroidTest`". That is wrong, and
 * this file is the counter-example: `performClick` and the semantics tree run on the JVM under
 * Robolectric here exactly as they do in `BlockLiftsLargeFontScreenshotTest`. Running them on a
 * device is also the one thing forbidden — `connectedAndroidTest` uninstalls the app and takes
 * the owner's training history with it (CLAUDE.md rule 3b).
 *
 * The control is rendered directly rather than through the sheet: the behaviour under test is
 * `SegmentedGridRow`'s own, and the sheet would add a dialog window between the assertion and it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SegmentedGridRowTest {

    @get:Rule
    val compose = createComposeRule()

    /**
     * PSM-02, the half that was never proved: a mis-tap can be taken back.
     *
     * `null` is "not reported", and the sheet exists to keep an untouched scale there. Before the
     * nullable argument, the first stray tap made that state unreachable for good.
     *
     * Verified RED first, with `onValueChange(option)` put back in both bands of
     * `SegmentedGridRow`. The failure is quoted verbatim in `implementation_log.md`.
     */
    @Test
    fun `re-tapping the selected cell reports null`() {
        val reported = mutableListOf<Int?>()
        compose.setContent {
            var selected by remember { mutableStateOf<Int?>(null) }
            IronLogTheme {
                SegmentedGridRow(
                    label = "Sleep Quality",
                    options = listOf(1, 2, 3, 4, 5),
                    selectedValue = selected,
                    onValueChange = { reported += it; selected = it },
                    display = { it.toString() }
                )
            }
        }

        compose.onNodeWithText("3").performClick()
        compose.onNodeWithText("3").performClick()

        assertEquals(
            "the second tap on the same cell must hand back null, not the value again",
            listOf(3, null),
            reported
        )
    }

    /**
     * PSM-03's measurable half. `Modifier.selectable(role = RadioButton)` puts the choice in the
     * accessibility tree; `clickable` would announce "double tap to activate" and say nothing
     * about what is chosen.
     *
     * What this test does NOT prove is that TalkBack reads it out. That stays `[UMÅLT]` — the
     * screen reader must not be turned on on the owner's phone (CLAUDE.md rule 30), and a
     * semantics assertion is not a substitute for hearing it.
     */
    @Test
    fun `each cell carries the radio role and its selected state`() {
        compose.setContent {
            IronLogTheme {
                SegmentedGridRow(
                    label = "Sleep Quality",
                    options = listOf(1, 2, 3, 4, 5),
                    selectedValue = 3,
                    onValueChange = {},
                    display = { it.toString() }
                )
            }
        }

        compose.onNodeWithText("3").assertIsSelected()
        compose.onNodeWithText("4").assertIsNotSelected()
        compose.onNodeWithText("3")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        compose.onNodeWithText("4")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        // The scale label is a heading so a screen reader can jump between the three scales
        // instead of swiping through fourteen cells to reach the next one.
        compose.onNodeWithText("SLEEP QUALITY")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }
}
