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

/**
 * The session report, pinned to the state the owner photographed on 2026-08-15, so the recorded
 * image can be held against the phone directly.
 *
 * `weekSessionsDone = 1` of `5` is load-bearing: it puts the periodization card in its quiet
 * branch (the read-only chip) rather than the one hosting the 56dp ADVANCE TO WEEK button, so
 * nothing else on screen competes with the footer at that size.
 */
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

    /**
     * Nothing to compare against — the first session on a program day, which the owner's phone can
     * no longer produce. Five of the eight numbers on this screen are comparisons, so this is
     * where it breaks; only duration, tonnage and set count survive.
     */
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

    /**
     * PSM-11: the block delta and the all-time delta are the SAME number.
     *
     * Not an edge case — block delta is `sessionMax − blockBest`, all-time delta is
     * `sessionMax − historicalBest`, so they coincide whenever the lifter's all-time best for
     * that lift was set inside the running block. For someone making progress that is the normal
     * session, and it is what the owner's phone showed: `+27.1 KG` printed twice, four lines
     * apart, under two labels claiming two comparisons.
     *
     * No golden had ever shown it, and the reason is this file: [summary]'s fixture makes the two
     * differ (−7.9 against +3.9). A golden is only as good as its fixture.
     */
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

    /**
     * PSM-17: a finished session that recorded nothing. `finishWorkout` has no set-count guard,
     * and "Finish Workout" gates only on `hasActiveWorkout`, so this is reachable — but it cannot
     * be produced on the owner's phone without abandoning a real session.
     *
     * Both halves of the comparison zone are gated on `totalCompletedSets > 0`, which is what
     * left the screen saying 0 KG, 0 PRs and a dash without a word about why.
     */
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

    /** Renders without recording, for the assertions that must not claim a second golden name. */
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
    fun `post session report first session ever`() =
        capture("post-session-report-first-session", dark = false, state = firstSession)

    /**
     * With a recent backup, which is what the owner's phone shows: the footer loses its warning
     * row. Pinned because that changes the footer's height — DONE's own position is unaffected,
     * the bar being bottom-anchored, and this is the golden that keeps it that way.
     *
     * The wall clock appears here and is deliberately the one exception. `BackupAgeLine` takes a
     * `nowMillis` parameter precisely so a golden can pin it, but `PostSessionFlashScreen` does not
     * expose it, and widening a production signature for one screenshot is the wrong trade. What
     * reaches the image is `backupAge(lastBackupAt, now)`, which buckets in DAYS — an hour lands in
     * RECENT on any clock, and RECENT renders nothing. The output is fixed even though the input is
     * not. If that bucket ever narrows below a day, thread `nowMillis` through instead.
     */
    @Test
    fun `post session report with recent backup`() = capture(
        "post-session-report-backed-up",
        dark = false,
        backupAt = System.currentTimeMillis() - 3_600_000L
    )

    /**
     * PSM-11 / AC-11: the delta string appears exactly ONCE in the card.
     *
     * Counted, not eyeballed. The finding was two identical chips four lines apart, and a golden
     * alone would only prove that whoever recorded it thought it looked right — `assertCountEquals`
     * fails if a second one comes back.
     *
     * The unmerged tree, so each `Text` is its own node: nothing here sets `mergeDescendants`
     * today, but a clickable ancestor added later would fold the chip into a parent and quietly
     * change what is being counted.
     */
    @Test
    fun `post session report when block best is all time best`() {
        capture("post-session-report-block-is-alltime", dark = false, state = blockBestIsAllTime)

        compose.onAllNodesWithText("+27.1 KG", useUnmergedTree = true).assertCountEquals(1)
        // The line that replaces the repeated chip, and the caption it cannot stand beside.
        compose.onNodeWithText("Block best is also the all-time best.", useUnmergedTree = true)
            .assertExists()
        compose.onAllNodesWithText("Block best, not all-time.", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    /**
     * AC-11b, the other half of PSM-11: when the two deltas DIFFER, the card is unchanged — both
     * chips, both labels. `post-session-report-light` is the golden that pins the pixels; this
     * pins the count, so a fix that suppressed the all-time row unconditionally fails here rather
     * than in a diff someone has to read.
     */
    @Test
    fun `post session report keeps both deltas when they differ`() {
        render(dark = false)

        compose.onAllNodesWithText("+3.9 KG", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("−7.9 KG", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("Block best, not all-time.", useUnmergedTree = true).assertExists()

        // PSM-15 / AC-15 on this same fixture. Asserted rather than read off the golden: on the
        // light capture the periodization card sits below the fold, so the pixels cannot show it
        // — `post-session-report-block-is-alltime` is the image that does.
        compose.onNodeWithText("session 1 of 5", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Wk 3 · session 1 of 5", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    /**
     * PSM-17: a session that recorded nothing says so.
     */
    @Test
    fun `post session report with no completed sets`() {
        capture("post-session-report-no-sets", dark = false, state = noSets)

        compose.onNodeWithText("No sets completed — nothing was recorded.", useUnmergedTree = true)
            .assertExists()
        // UX-11's line stays withheld here: with nothing recorded, promising a baseline for next
        // time would be false, and that reasoning is not this round's to reverse.
        compose.onAllNodesWithText(
            "Nothing to compare against yet — this session sets the baseline",
            useUnmergedTree = true
        ).assertCountEquals(0)
    }

    /**
     * PSM-19 (dækning): the All-Time branch of `primaryTitle` used to exist in code but in
     * zero of seven tests — the only `periodization` fixture is INTENSIFICATION and both
     * fixtures that render the hero card carry `topBlockLiftName != null`, so the `else`
     * branch never executed. A re-added period would have stayed green everywhere.
     *
     * `topBlockLiftName = null` forces the `else`; `heroCardPresent` does not depend on it
     * (totalCompletedSets / heroName / heroDelta), so the card still renders with its header.
     * The block branch ("e1RM vs Intensification Best") is the one photographed in all six
     * report goldens — the else branch is the half that had no witness at all.
     */
    @Test
    fun `post session report all time best title when no block lift`() {
        render(dark = false, state = summary.copy(topBlockLiftName = null, topBlockLiftDelta = null))
        compose.onNodeWithText("e1RM vs All-Time Best", useUnmergedTree = true)
            .assertExists()
    }
}
