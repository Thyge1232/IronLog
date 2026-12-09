package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.Equal
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** R5:LOGIC-010/UX-013: the Next-time row shows the weight it came from and the direction it moved. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class NextSessionTargetCardTest {

    @get:Rule
    val compose = createComposeRule()

    private val summary = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 83,
        prsBroken = 0,
        topLiftName = null,
        topLiftDelta = null,
        totalCompletedSets = 18,
        hasRpeData = true,
        previousSessionTonnage = null,
        previousSessionDurationMinutes = null,
        durationDeltaMinutes = null,
        avgSignedRpeDeviation = null,
        liftDeltas = emptyList(),
        volumeDeltaKg = null,
        blockPRsBroken = 0,
        topBlockLiftName = null,
        topBlockLiftDelta = null,
        blockLiftDeltas = emptyList()
    )

    private fun target(
        exerciseName: String = "Bench Press",
        oldWeight: Double? = null,
        weight: Double = 102.5,
        direction: WeightDirection = WeightDirection.SAME,
        verdict: SessionVerdict = SessionVerdict.HOLD,
        isRpeMissing: Boolean = false
    ) = NextSessionTargetUi(
        exerciseName = exerciseName,
        weight = weight,
        reps = 5,
        rpe = 7f,
        isRpeMissing = isRpeMissing,
        verdict = verdict,
        oldWeight = oldWeight,
        direction = direction
    )

    @Test
    fun `a moved weight shows where it came from`() {
        assertEquals(
            "100 →",
            nextWeightStart(target(oldWeight = 100.0, direction = WeightDirection.UP))
        )
        assertEquals(
            "102.5 kg × 5",
            nextWeightLabel(target(oldWeight = 100.0, direction = WeightDirection.UP))
        )
        assertEquals(
            "30 →",
            nextWeightStart(target(oldWeight = 30.0, weight = 27.5, direction = WeightDirection.DOWN))
        )
        assertEquals(null, nextWeightStart(target()))
        assertEquals(
            null,
            nextWeightStart(target(oldWeight = 100.0, weight = 100.0, direction = WeightDirection.SAME))
        )
    }

    @Test
    fun `the icon follows the weight, not the verdict`() {
        assertEquals(
            Lucide.ArrowUp,
            nextWeightIcon(target(oldWeight = 100.0, direction = WeightDirection.UP, verdict = SessionVerdict.HOLD))
        )
        assertEquals(
            Lucide.Equal,
            nextWeightIcon(target(oldWeight = 100.0, direction = WeightDirection.SAME, verdict = SessionVerdict.PROGRESS))
        )
        assertEquals(
            Lucide.ArrowDown,
            nextWeightIcon(target(oldWeight = 100.0, direction = WeightDirection.DOWN, verdict = SessionVerdict.PROGRESS))
        )
        // Without a start weight the verdict still owns the arrow.
        assertEquals(Lucide.ArrowUp, nextWeightIcon(target(verdict = SessionVerdict.PROGRESS)))
    }

    @Test
    fun `a held weight is not repeated under the row`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    nextSessionTargets = listOf(
                        target(oldWeight = 100.0, weight = 100.0, direction = WeightDirection.SAME)
                    ),
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("100 kg × 5").assertExists()
        compose.onNodeWithText("Hold").assertExists()
        compose.onAllNodesWithText("Weight held").assertCountEquals(0)
    }

    /** K3-03: a hold caused by missing RPE is named once, not as both a hold and a missing RPE. */
    @Test
    fun `a hold with missing RPE does not also say the weight was held`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    nextSessionTargets = listOf(
                        target(
                            oldWeight = 100.0,
                            weight = 100.0,
                            direction = WeightDirection.SAME,
                            isRpeMissing = true
                        )
                    ),
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("Hold · RPE missing").assertExists()
        compose.onAllNodesWithText("Held — RPE missing on the working set").assertCountEquals(0)
        compose.onAllNodesWithText("Weight held").assertCountEquals(0)
    }

    @Test
    fun `next time header says auto-updated instead of written to the program`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    nextSessionTargets = listOf(target(oldWeight = 100.0, direction = WeightDirection.UP)),
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("Auto-updated").assertExists()
        compose.onAllNodesWithText("written to the program").assertCountEquals(0)
    }

    @Test
    fun `a changed weight is not called held`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    nextSessionTargets = listOf(
                        target(oldWeight = 100.0, direction = WeightDirection.UP)
                    ),
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("100 →").assertExists()
        compose.onNodeWithText("102.5 kg × 5").assertExists()
        compose.onAllNodesWithText("Weight held").assertCountEquals(0)
    }

    /** R8:UI-001: 2-rækkers layout med øvelsesnavn i række 1 og transition i række 2. */
    @Test
    fun `next session targets render two row layout per exercise`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    nextSessionTargets = listOf(
                        target(
                            exerciseName = "Barbell Incline Bench Press Long Name",
                            oldWeight = 100.0,
                            direction = WeightDirection.UP
                        ),
                        target(
                            exerciseName = "Triceps Pushdown",
                            oldWeight = 40.0,
                            weight = 40.0,
                            direction = WeightDirection.SAME
                        )
                    ),
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("Barbell Incline Bench Press Long Name").assertExists()
        compose.onNodeWithText("100 →").assertExists()
        compose.onNodeWithText("102.5 kg × 5").assertExists()
        compose.onNodeWithText("Triceps Pushdown").assertExists()
        compose.onAllNodesWithText("Weight held").assertCountEquals(0)
        compose.onNodeWithText("40 kg × 5").assertExists()
    }
}
