package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class Wave3LogSheetsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun shareSummary(prs: List<AnalyticsCalculator.LiftDelta>) = AnalyticsCalculator.SessionSummary(
        durationMinutes = 54,
        totalTonnage = 8_420.0,
        rpeCompliancePercent = 90,
        prsBroken = prs.size,
        topLiftName = prs.firstOrNull()?.name,
        topLiftDelta = prs.firstOrNull()?.deltaKg,
        totalCompletedSets = 16,
        hasRpeData = true,
        previousSessionTonnage = 8_000.0,
        previousSessionDurationMinutes = 51,
        durationDeltaMinutes = 3,
        avgSignedRpeDeviation = 0f,
        liftDeltas = prs,
        volumeDeltaKg = 420.0,
        blockPRsBroken = 0,
        topBlockLiftName = null,
        topBlockLiftDelta = null,
        blockLiftDeltas = emptyList()
    )

    @Test
    fun `plate calculator sheet light`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                PlateCalculatorSheet(
                    exerciseName = "Bench Press",
                    initialWeightKg = 102.5,
                    barWeightKg = 20.0,
                    availablePlatesKg = PlateCalculator.availablePlates(include25Kg = true, include125Kg = true),
                    onDismiss = {},
                    onApplyWeight = {}
                )
            }
        }
        compose.onAllNodesWithText("Plate calculator").assertCountEquals(1)
        captureScreenRoboImage("src/test/screenshots/plate-calculator-sheet-light.png")
    }

    @Test
    fun `plate calculator sheet dark`() {
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                PlateCalculatorSheet(
                    exerciseName = "Bench Press",
                    initialWeightKg = 102.5,
                    barWeightKg = 20.0,
                    availablePlatesKg = PlateCalculator.availablePlates(include25Kg = true, include125Kg = true),
                    onDismiss = {},
                    onApplyWeight = {}
                )
            }
        }
        compose.onAllNodesWithText("Plate calculator").assertCountEquals(1)
        captureScreenRoboImage("src/test/screenshots/plate-calculator-sheet-dark.png")
    }

    @Test
    fun `warmup ramp sheet light`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                WarmupRampSheet(
                    exerciseName = "Back Squat",
                    workingWeightKg = 140.0,
                    barWeightKg = 20.0,
                    checkedSteps = setOf(1, 2),
                    onToggleStep = {},
                    onStartWarmupRest = {},
                    onDismiss = {}
                )
            }
        }
        compose.onAllNodesWithText("Warm-up ramp").assertCountEquals(1)
        captureScreenRoboImage("src/test/screenshots/warmup-ramp-sheet-light.png")
    }

    @Test
    fun `warmup ramp sheet dark`() {
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                WarmupRampSheet(
                    exerciseName = "Back Squat",
                    workingWeightKg = 140.0,
                    barWeightKg = 20.0,
                    checkedSteps = setOf(1, 2),
                    onToggleStep = {},
                    onStartWarmupRest = {},
                    onDismiss = {}
                )
            }
        }
        compose.onAllNodesWithText("Warm-up ramp").assertCountEquals(1)
        captureScreenRoboImage("src/test/screenshots/warmup-ramp-sheet-dark.png")
    }

    @Test
    fun `post session share card light`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    PostSessionShareCard(
                        summary = shareSummary(
                            listOf(
                                AnalyticsCalculator.LiftDelta("Bench Press", 2.5, 102.5, 5, 119.6),
                                AnalyticsCalculator.LiftDelta("Overhead Press", 1.5, 65.0, 6, 78.0),
                                AnalyticsCalculator.LiftDelta("Barbell Row", 2.0, 90.0, 8, 114.0),
                                AnalyticsCalculator.LiftDelta("Incline Press", 1.0, 80.0, 8, 101.3),
                                AnalyticsCalculator.LiftDelta("Overflow Lift", 5.0, 50.0, 10, 66.7)
                            )
                        ),
                        workoutTitle = "Upper Strength",
                        dateLabel = "Wed, Oct 28"
                    )
                }
            }
        }
        compose.onAllNodesWithText("Overflow Lift").assertCountEquals(0)
        compose.onAllNodesWithText("Bodyweight", substring = true).assertCountEquals(0)
        compose.onRoot().captureRoboImage("src/test/screenshots/post-session-share-card-light.png")
    }

    @Test
    fun `post session share card dark`() {
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    PostSessionShareCard(
                        summary = shareSummary(emptyList()),
                        workoutTitle = "Lower Hypertrophy",
                        dateLabel = "Wed, Oct 28"
                    )
                }
            }
        }
        compose.onAllNodesWithText("Session logged").assertCountEquals(1)
        compose.onRoot().captureRoboImage("src/test/screenshots/post-session-share-card-dark.png")
    }
}
