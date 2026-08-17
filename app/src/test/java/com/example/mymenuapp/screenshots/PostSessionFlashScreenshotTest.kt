package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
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

    private fun capture(
        name: String,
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
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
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
}
