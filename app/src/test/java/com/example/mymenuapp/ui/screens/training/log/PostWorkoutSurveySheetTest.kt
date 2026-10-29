package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** B5-02/B5-06/B5-07: rækkens mærkning, den faste notehøjde og den valgte flises kant. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PostWorkoutSurveySheetTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show() {
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(onDismiss = {}, onSubmit = { _, _, _, _ -> })
            }
        }
    }

    /** B5-02: 6–10 må ikke kunne læses som reps. */
    @Test
    fun `the effort row names the RPE span`() {
        show()

        compose.onNodeWithText("Effort (RPE 6–10)").assertExists()
        compose.onNodeWithText("Session effort").assertDoesNotExist()
    }

    /** #86(e): a finish with one unfinished set must still say so before the workout is saved. */
    @Test
    fun `one unfinished set is warned about before the workout is saved`() {
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, _, _ -> },
                    incompleteSets = 1
                )
            }
        }

        compose.onNodeWithText("1 incomplete set").assertExists()
        compose.onNodeWithText(
            "Incomplete sets stay in the log but count as neither hard sets nor volume."
        ).assertExists()
    }

    /** B5-07: noten må ikke skubbe Bodyweight-feltet, hverken når den kommer eller forsvinder. */
    @Test
    fun `the max effort note does not move the row below`() {
        show()
        val before = compose.onNodeWithText("Bodyweight (kg)").getUnclippedBoundsInRoot()

        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Max effort").assertExists()
        val selected = compose.onNodeWithText("Bodyweight (kg)").getUnclippedBoundsInRoot()

        compose.onNodeWithText("10").performClick()
        val deselected = compose.onNodeWithText("Bodyweight (kg)").getUnclippedBoundsInRoot()

        assertEquals(before.top.value, selected.top.value, 0.5f)
        assertEquals(before.top.value, deselected.top.value, 0.5f)
    }

    /** B5-06/#70: den valgte flise rammes af SelectedOutline, ikke af containerfylden (`secondaryContainer`, #51). */
    @Test
    fun `the selected cell border is the selected outline`() {
        var border: BorderStroke? = null
        var primary: Color? = null
        var container: Color? = null
        compose.setContent {
            IronLogTheme {
                border = segmentCellBorder(isSelected = true)
                primary = MaterialTheme.colorScheme.primary
                container = MaterialTheme.colorScheme.secondaryContainer
            }
        }

        val stroke = requireNotNull(border)
        val brush = requireNotNull(stroke.brush as? SolidColor)
        assertEquals(1.dp, stroke.width)
        assertEquals(primary, brush.value)
        assertNotEquals(container, brush.value)
    }
}
