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
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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

/** PSM-14: PostWorkoutSurveyDialog scale promises, run on the JVM under Robolectric (never connectedAndroidTest, rule 3b). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SegmentedGridRowTest {

    @get:Rule
    val compose = createComposeRule()

    /** PSM-02: re-tapping the selected cell reports null. */
    @Test
    fun `re-tapping the selected cell reports null`() {
        val reported = mutableListOf<Int?>()
        compose.setContent {
            var selected by remember { mutableStateOf<Int?>(null) }
            IronLogTheme {
                SegmentedGridRow(
                    label = "Sleep quality",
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

    /** PSM-03: radio role and selected state in the semantics tree. TalkBack readout is [UMÅLT]. */
    @Test
    fun `each cell carries the radio role and its selected state`() {
        compose.setContent {
            IronLogTheme {
                SegmentedGridRow(
                    label = "Sleep quality",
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
        compose.onNodeWithText("Sleep quality")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    /** Noten følger den valgte celles venstrekant, ikke rækkens venstrekant. */
    @Test
    fun `the max effort note sits under the selected last cell`() {
        compose.setContent {
            IronLogTheme {
                SegmentedGridRow(
                    label = "Session effort",
                    options = listOf(6f, 7f, 8f, 9f, 10f),
                    selectedValue = 10f,
                    onValueChange = {},
                    display = { it.toInt().toString() },
                    selectedNote = { if (it == 10f) "Max effort" else null }
                )
            }
        }

        val lastCell = compose.onNodeWithText("10").getUnclippedBoundsInRoot()
        val note = compose.onNodeWithText("Max effort").getUnclippedBoundsInRoot()

        assertEquals(
            "note must start at the selected last cell's left edge",
            lastCell.left.value,
            note.left.value,
            1f
        )
    }

    /** Samme note ved et lavt valg skal også følge den valgte celles venstrekant, ikke rækkens. */
    @Test
    fun `a low selection aligns the note with the selected cell`() {
        compose.setContent {
            IronLogTheme {
                SegmentedGridRow(
                    label = "Session effort",
                    options = listOf(6f, 7f, 8f, 9f, 10f),
                    selectedValue = 7f,
                    onValueChange = {},
                    display = { it.toInt().toString() },
                    selectedNote = { if (it == 7f) "Max effort" else null }
                )
            }
        }

        val selectedCell = compose.onNodeWithText("7").getUnclippedBoundsInRoot()
        val note = compose.onNodeWithText("Max effort").getUnclippedBoundsInRoot()

        assertEquals(
            "note must start at the selected low cell's left edge, not at the row's",
            selectedCell.left.value,
            note.left.value,
            1f
        )
    }
}
