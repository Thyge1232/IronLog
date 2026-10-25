package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.log.PostSessionFlashScreen
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PostSessionFlashScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val summary = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 83,
        prsBroken = 0,
        topLiftName = "Lat Pulldown",
        topLiftDelta = -7.9,
        totalCompletedSets = 18,
        hasRpeData = true,
        previousSessionTonnage = 7_294.0,
        previousSessionDurationMinutes = 54,
        durationDeltaMinutes = 3,
        avgSignedRpeDeviation = 0.1f,
        liftDeltas = listOf(AnalyticsCalculator.LiftDelta("Lat Pulldown", -7.9)),
        volumeDeltaKg = -51.0,
        blockPRsBroken = 2,
        topBlockLiftName = "Lat Pulldown",
        topBlockLiftDelta = 3.9,
        blockLiftDeltas = listOf(
            AnalyticsCalculator.LiftDelta("Lat Pulldown", 3.9),
            AnalyticsCalculator.LiftDelta("JM Press Smith", 1.7)
        )
    )

    private val periodization = ProgramPeriodization(
        programId = 1L,
        programName = "Upper/Lower Bench",
        blockType = BlockType.INTENSIFICATION,
        weekInBlock = 3,
        currentWeek = 3,
        progressionScheme = "DOUBLE_PROGRESSION"
    )

    private val firstSession = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 0,
        prsBroken = 0,
        topLiftName = null,
        topLiftDelta = null,
        totalCompletedSets = 18,
        hasRpeData = false,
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

    private val blockBestIsAllTime = summary.copy(
        topLiftName = "Lat Pulldown",
        topLiftDelta = 27.1,
        topBlockLiftName = "Lat Pulldown",
        topBlockLiftDelta = 27.1,
        prsBroken = 1,
        blockPRsBroken = 2,
        liftDeltas = listOf(AnalyticsCalculator.LiftDelta("Lat Pulldown", 27.1)),
        blockLiftDeltas = listOf(
            AnalyticsCalculator.LiftDelta("Lat Pulldown", 27.1),
            AnalyticsCalculator.LiftDelta("JM Press Smith", 1.7)
        )
    )

    private val noSets = AnalyticsCalculator.SessionSummary(
        durationMinutes = 11,
        totalTonnage = 0.0,
        rpeCompliancePercent = 0,
        prsBroken = 0,
        topLiftName = null,
        topLiftDelta = null,
        totalCompletedSets = 0,
        hasRpeData = false,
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

    private fun capture(
        name: String,
        dark: Boolean,
        state: AnalyticsCalculator.SessionSummary = summary,
        backupAt: Long? = null
    ) {
        render(dark = dark, state = state, backupAt = backupAt)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun render(
        dark: Boolean,
        state: AnalyticsCalculator.SessionSummary = summary,
        backupAt: Long? = null
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                PostSessionFlashScreen(
                    summary = state,
                    isToday = true,
                    activePeriodization = periodization,
                    weekSessionsDone = 1,
                    weekSessionsTotal = 5,
                    lastBackupAt = backupAt,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onDone = {}
                )
            }
        }
    }

    @Test
    fun `post session report light`() = capture("post-session-report-light", dark = false)

    @Test
    fun `post session report dark`() = capture("post-session-report-dark", dark = true)

    @Test
    fun `post session report header and stat tiles`() {
        render(dark = false)

        compose.onNodeWithText("Workout complete", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Upper/Lower Bench", useUnmergedTree = true).assertExists()
        listOf("Duration", "Volume", "RPE vs plan", "Sets").forEach { label ->
            compose.onNodeWithText(label, useUnmergedTree = true).assertExists()
        }
        compose.onNodeWithText("57", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("vs same workout +3 min", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("83% of sets on plan", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("WORKOUT COMPLETE", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `post session report first session ever`() =
        capture("post-session-report-first-session", dark = false, state = firstSession)

    @Test
    fun `post session report with recent backup`() = capture(
        "post-session-report-backed-up",
        dark = false,
        backupAt = System.currentTimeMillis() - 3_600_000L
    )

    @Test
    fun `post session report when block best is all time best`() {
        capture("post-session-report-block-is-alltime", dark = false, state = blockBestIsAllTime)

        compose.onAllNodesWithText("+27.1 KG", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("Block best is also the all-time best.", useUnmergedTree = true)
            .assertExists()
        compose.onAllNodesWithText("Block best, not all-time.", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `post session report keeps both deltas when they differ`() {
        render(dark = false)

        compose.onAllNodesWithText("+3.9 KG", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("−7.9 KG", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("Block best, not all-time.", useUnmergedTree = true).assertExists()

        compose.onNodeWithText("session 1 of 5", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Wk 3 · session 1 of 5", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `post session report with no completed sets`() {
        capture("post-session-report-no-sets", dark = false, state = noSets)

        compose.onNodeWithText("No sets recorded", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Workout complete", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("No sets completed — nothing was recorded.", useUnmergedTree = true)
            .assertCountEquals(0)
        compose.onAllNodesWithText(
            "Nothing to compare against yet — this session sets the baseline",
            useUnmergedTree = true
        ).assertCountEquals(0)
    }

    @Test
    fun `post session report all time best title when no block lift`() {
        render(dark = false, state = summary.copy(topBlockLiftName = null, topBlockLiftDelta = null))
        compose.onNodeWithText("e1RM vs All-Time Best", useUnmergedTree = true)
            .assertExists()
    }
}
