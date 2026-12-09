package com.example.mymenuapp.screenshots

import androidx.compose.ui.unit.height
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.ui.screens.training.log.NextSessionTargetUi
import com.example.mymenuapp.ui.screens.training.log.PostSessionFlashScreen
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.WeightDirection
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        liftDeltas = listOf(
            AnalyticsCalculator.LiftDelta(
                name = "Lat Pulldown",
                deltaKg = -7.9,
                bestWeight = 75.0,
                bestReps = 8,
                bestE1rm = 95.0
            )
        ),
        volumeDeltaKg = -51.0,
        blockPRsBroken = 2,
        topBlockLiftName = "Lat Pulldown",
        topBlockLiftDelta = 3.9,
        blockLiftDeltas = listOf(
            AnalyticsCalculator.LiftDelta(
                name = "Lat Pulldown",
                deltaKg = 3.9,
                bestWeight = 75.0,
                bestReps = 8,
                bestE1rm = 95.0
            ),
            AnalyticsCalculator.LiftDelta(
                name = "JM Press Smith",
                deltaKg = 1.7,
                bestWeight = 60.0,
                bestReps = 8,
                bestE1rm = 76.0
            )
        ),
        workingSets = 15,
        completedExercises = 5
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
        liftDeltas = listOf(
            AnalyticsCalculator.LiftDelta(
                name = "Lat Pulldown",
                deltaKg = 27.1,
                bestWeight = 90.0,
                bestReps = 6,
                bestE1rm = 108.0
            )
        ),
        blockLiftDeltas = listOf(
            AnalyticsCalculator.LiftDelta(
                name = "Lat Pulldown",
                deltaKg = 27.1,
                bestWeight = 90.0,
                bestReps = 6,
                bestE1rm = 108.0
            ),
            AnalyticsCalculator.LiftDelta(
                name = "JM Press Smith",
                deltaKg = 1.7,
                bestWeight = 60.0,
                bestReps = 8,
                bestE1rm = 76.0
            )
        )
    )

    private fun capture(
        name: String,
        dark: Boolean,
        state: AnalyticsCalculator.SessionSummary = summary,
        backupAt: Long? = null,
        targets: List<NextSessionTargetUi> = emptyList()
    ) {
        render(dark = dark, state = state, backupAt = backupAt, targets = targets)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun render(
        dark: Boolean,
        state: AnalyticsCalculator.SessionSummary = summary,
        backupAt: Long? = null,
        targets: List<NextSessionTargetUi> = emptyList()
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
                    nextSessionTargets = targets,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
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
        compose.onNodeWithText("vs same workout · +3 min", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("15 working · 3 warm-up", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("83% within ±0.25", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("on plan", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("plan", useUnmergedTree = true, substring = true)
            .assertCountEquals(1)
        compose.onAllNodesWithText("WORKOUT COMPLETE", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `post session report first session ever`() =
        capture("post-session-report-first-session", dark = false, state = firstSession)

    @Test
    fun `post session report first session ever dark`() =
        capture("post-session-report-first-session-dark", dark = true, state = firstSession)

    @Test
    fun `post session report with recent backup`() {
        capture(
            "post-session-report-backed-up",
            dark = false,
            backupAt = System.currentTimeMillis() - 3_600_000L
        )
        compose.onAllNodesWithText("Last backup today", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `post session report with recent backup dark`() {
        capture(
            "post-session-report-backed-up-dark",
            dark = true,
            backupAt = System.currentTimeMillis() - 3_600_000L
        )
        compose.onAllNodesWithText("Last backup today", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `post session report when block best is all time best`() {
        capture("post-session-report-block-is-alltime", dark = false, state = blockBestIsAllTime)
    }

    @Test
    fun `post session report when block best is all time best dark`() {
        capture("post-session-report-block-is-alltime-dark", dark = true, state = blockBestIsAllTime)

        compose.onAllNodesWithText("+27.1 kg e1RM", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("New all-time PR", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("90 kg × 6 · 108.0 kg e1RM", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Also a block PR", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("New block PR", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("All-time — same lift", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `post session report keeps block delta and drops negative all-time noise`() {
        render(dark = false)

        compose.onAllNodesWithText("+3.9 kg e1RM", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("New block PR", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("75 kg × 8 · 95.0 kg e1RM", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("vs all-time best −7.9 kg e1RM", useUnmergedTree = true)
            .assertCountEquals(0)
        compose.onAllNodesWithText("All-time — same lift", useUnmergedTree = true)
            .assertCountEquals(0)
        compose.onAllNodesWithText("−7.9 kg", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("Block best, not all-time.", useUnmergedTree = true)
            .assertCountEquals(0)

        compose.onNodeWithText(
            "Intensification · week 3 of 3",
            useUnmergedTree = true
        ).assertExists()
        compose.onNodeWithText("Session 1 of 5 this week", useUnmergedTree = true)
            .assertExists()
        compose.onNodeWithText("Advance week early", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Advances program", useUnmergedTree = true).assertCountEquals(0)
        // UX-07: Export CSV moved to a discreet scroll action so the footer stays slim.
        compose.onAllNodesWithText("Export CSV", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `records card renders above next time card`() {
        render(dark = false, targets = nextTargets)

        val recordsTop = compose.onNodeWithText("Records", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().top
        val nextTimeTop = compose.onNodeWithText("Next time", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().top
        assertTrue("Records ($recordsTop) must appear above Next time ($nextTimeTop)", recordsTop < nextTimeTop)
    }

    @Test
    fun `records card has one title whatever the baseline`() {
        render(dark = false, state = summary.copy(topBlockLiftName = null, topBlockLiftDelta = null))
        compose.onNodeWithText("Records", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("e1RM vs All-Time Best", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `a negative top lift is called closest to best, not top lift`() {
        render(dark = false, state = summary.copy(topBlockLiftName = null, topBlockLiftDelta = null))
        compose.onNodeWithText("Closest to best", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Top lift", useUnmergedTree = true).assertCountEquals(0)
    }

    private val nextTargets = listOf(
        NextSessionTargetUi(
            exerciseName = "Bench Press",
            weight = 102.5,
            reps = 5,
            rpe = 7f,
            verdict = SessionVerdict.PROGRESS,
            oldWeight = 100.0,
            direction = WeightDirection.UP
        ),
        NextSessionTargetUi(
            exerciseName = "Back Squat",
            weight = 120.0,
            reps = 5,
            rpe = 7f,
            isRpeMissing = true,
            verdict = SessionVerdict.HOLD,
            oldWeight = 120.0,
            direction = WeightDirection.SAME
        )
    )

    private val shortTargets = listOf(
        NextSessionTargetUi(
            exerciseName = "Triceps Pushdown",
            weight = 27.5,
            reps = 12,
            rpe = 8f,
            verdict = SessionVerdict.REGRESS,
            failureStreak = 2,
            oldWeight = 30.0,
            direction = WeightDirection.DOWN
        )
    )

    /** DoubleProgression has no streak counter, so the card must not invent an ordinal. */
    private val doubleProgressionShortTargets = listOf(
        NextSessionTargetUi(
            exerciseName = "Triceps Pushdown",
            weight = 27.5,
            reps = 12,
            rpe = 8f,
            verdict = SessionVerdict.REGRESS,
            failureStreak = 0,
            oldWeight = 27.5,
            direction = WeightDirection.SAME
        )
    )

    /** A6: one row per weight direction; the middle row holds its weight. */
    private val directionTargets = listOf(
        NextSessionTargetUi(
            exerciseName = "Bench Press",
            weight = 102.5,
            reps = 5,
            rpe = 7f,
            verdict = SessionVerdict.PROGRESS,
            oldWeight = 100.0,
            direction = WeightDirection.UP
        ),
        NextSessionTargetUi(
            exerciseName = "Back Squat",
            weight = 120.0,
            reps = 5,
            rpe = 7f,
            verdict = SessionVerdict.HOLD,
            oldWeight = 120.0,
            direction = WeightDirection.SAME
        ),
        NextSessionTargetUi(
            exerciseName = "Triceps Pushdown",
            weight = 27.5,
            reps = 12,
            rpe = 8f,
            verdict = SessionVerdict.REGRESS,
            failureStreak = 2,
            oldWeight = 30.0,
            direction = WeightDirection.DOWN
        )
    )

    @Test
    fun `next time direction light`() =
        capture("post-session-next-direction-light", dark = false, targets = directionTargets)

    @Test
    fun `next time direction dark`() =
        capture("post-session-next-direction-dark", dark = true, targets = directionTargets)

    @Test
    fun `next session light`() =
        capture("post-session-next-light", dark = false, targets = nextTargets)

    @Test
    fun `next session dark`() =
        capture("post-session-next-dark", dark = true, targets = nextTargets)

    @Test
    fun `next time regress light`() =
        capture("post-session-next-regress-light", dark = false, targets = shortTargets)

    @Test
    fun `next time regress dark`() =
        capture("post-session-next-regress-dark", dark = true, targets = shortTargets)

    @Test
    fun `next time double progression regress light`() =
        capture(
            "post-session-next-dp-regress-light",
            dark = false,
            targets = doubleProgressionShortTargets
        )

    @Test
    fun `next time double progression regress dark`() =
        capture(
            "post-session-next-dp-regress-dark",
            dark = true,
            targets = doubleProgressionShortTargets
        )

    @Test
    fun `double progression has no ordinal because it counts no streak`() {
        render(dark = false, targets = doubleProgressionShortTargets)

        compose.onNodeWithText("Reps short", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Reps short · 1st", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("Reps short · 0th", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `name gets its own line above the verdict and weight`() {
        render(dark = false, targets = doubleProgressionShortTargets)

        val name = compose.onNodeWithText("Triceps Pushdown", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val verdict = compose.onNodeWithText("Reps short", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val weight = compose.onNodeWithText("27.5 kg × 12", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()

        assertTrue("the name spans the row", name.right.value >= root.right.value - 40f)
        assertTrue("the verdict sits on the line below name", verdict.top.value >= name.bottom.value - 1f)
        val centers = listOf(verdict, weight).map { (it.top.value + it.bottom.value) / 2f }
        val spread = centers.maxOrNull()!! - centers.minOrNull()!!
        assertTrue("verdict and weight share the second line, spread ${spread}dp", spread <= 1f)
    }

    @Test
    fun `a long name keeps the verdict and weight on the next line`() {
        val longName = "Standing Single-Arm Cable Triceps Pushdown"
        render(
            dark = false,
            targets = doubleProgressionShortTargets.map { it.copy(exerciseName = longName) }
        )

        val name = compose.onNodeWithText(longName, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val verdict = compose.onNodeWithText("Reps short", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val weight = compose.onNodeWithText("27.5 kg × 12", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()

        assertTrue("the name spans the row", name.right.value >= root.right.value - 40f)
        assertTrue("the verdict is below the name", verdict.top.value >= name.bottom.value - 1f)
        assertTrue("the weight is not pushed out of the card", weight.right <= root.right)
    }

    /** The board has a fixed 64px weight column, so the numbers line up whatever the verdict says. */
    @Test
    fun `weights share one right edge even when the verdicts differ in length`() {
        render(
            dark = false,
            targets = listOf(
                doubleProgressionShortTargets.first().copy(
                    exerciseName = "Cable Fly",
                    weight = 25.0,
                    verdict = SessionVerdict.PROGRESS
                ),
                doubleProgressionShortTargets.first()
            )
        )

        val progressWeight = compose.onNodeWithText("25 kg × 12", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val shortWeight = compose.onNodeWithText("27.5 kg × 12", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        assertEquals(
            "both weights end on the same right edge",
            progressWeight.right.value,
            shortWeight.right.value,
            1f
        )
    }

    @Test
    fun `next session names every exercise and the weight it will start at`() {
        render(dark = false, targets = nextTargets)

        compose.onNodeWithText("Next time", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Auto-updated", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("written to the program", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithText("Bench Press", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("102.5 kg × 5", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Back Squat", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("120 kg × 5", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("102.5 kg × 5 @ 7", useUnmergedTree = true)
            .assertCountEquals(0)
        compose.onNodeWithText("Progress", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Hold · RPE missing", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Held — RPE missing on the working set", useUnmergedTree = true)
            .assertCountEquals(0)
        compose.onAllNodesWithText("No change — RPE missing", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `a second short session names the streak and why the weight drops`() {
        render(dark = false, targets = shortTargets)

        compose.onNodeWithText("Reps short · 2nd", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(
            "Short 2 sessions in a row, so the weight drops one step",
            useUnmergedTree = true
        ).assertExists()
    }

    @Test
    fun `a first short session has no drop note because the weight holds`() {
        render(dark = false, targets = shortTargets.map { it.copy(failureStreak = 1) })

        compose.onNodeWithText("Reps short · 1st", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText(
            "Short 2 sessions in a row, so the weight drops one step",
            useUnmergedTree = true
        ).assertCountEquals(0)
    }

    @Test
    fun `the drop note counts the streak instead of saying two`() {
        render(dark = false, targets = shortTargets.map { it.copy(failureStreak = 3) })

        compose.onNodeWithText("Reps short · 3rd", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(
            "Short 3 sessions in a row, so the weight drops one step",
            useUnmergedTree = true
        ).assertExists()
    }

    @Test
    fun `a target with RPE has no hold note`() {
        render(dark = false, targets = nextTargets.take(1))

        compose.onNodeWithText("Next time", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("102.5 kg × 5", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Held — RPE missing on the working set", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    /** #93.4: a long exercise name wraps to two lines while the verdict and weight stay whole. */
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `next time keeps verdict and weight whole at large font`() {
        val longName = "Incline Dumbbell Bench Press Close Grip"
        capture(
            "post-session-next-large-font-light",
            dark = false,
            targets = shortTargets.map { it.copy(exerciseName = longName) }
        )

        val verdict = compose.onNodeWithText("Reps short · 2nd", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val weight = compose.onNodeWithText("27.5 kg × 12", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val start = compose.onNodeWithText("30 →", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val name = compose.onNodeWithText(longName, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertTrue("the verdict stays on one line", verdict.height.value < 24f * 1.3f)
        assertTrue("the name spans the row", name.right.value >= root.right.value - 40f)
        assertTrue("the verdict is below the name", verdict.top.value >= name.bottom.value - 1f)
        assertTrue("the old weight is above the target", start.bottom.value <= weight.top.value + 1f)
        assertTrue("the target weight is not pushed out of the card", weight.right.value <= root.right.value)
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `next time keeps verdict and weight whole at large font dark`() {
        val longName = "Incline Dumbbell Bench Press Close Grip"
        capture(
            "post-session-next-large-font-dark",
            dark = true,
            targets = shortTargets.map { it.copy(exerciseName = longName) }
        )
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `post session report large font light`() =
        capture("post-session-report-large-font-light", dark = false)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `post session report large font dark`() =
        capture("post-session-report-large-font-dark", dark = true)
}
