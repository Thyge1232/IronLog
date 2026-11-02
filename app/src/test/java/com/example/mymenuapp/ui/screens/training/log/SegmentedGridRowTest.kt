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
        // A11Y-009: the radio carries the scale name so "1, radio button" never stands alone.
        compose.onNodeWithText("3").assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf("Sleep quality, 3")
            )
        )
        compose.onNodeWithText("4").assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf("Sleep quality, 4")
            )
        )
        // The scale label is a heading so a screen reader can jump between the three scales
        // instead of swiping through fourteen cells to reach the next one.
        compose.onNodeWithText("Sleep quality")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }
}
