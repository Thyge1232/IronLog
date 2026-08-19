package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.domain.BlockLift
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.BlockOutcomeTally
import com.example.mymenuapp.domain.RpeAdherence
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.domain.SessionDuration
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the Overall card puts on screen — OC-02's removal, AC5's boundary, and the state-gaps.
 *
 * A golden proves the card looks the way it looked when the golden was taken. It cannot say that a
 * value is ABSENT, which is most of what this round did: rest days gone, a rate withheld under
 * seven days, a duration row withheld under its coverage threshold. Those are assertions, and they
 * belong where a diff can break them.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class OverallCardTest {

    @get:Rule
    val compose = createComposeRule()

    private val nbsp = BlockOutcome.NBSP
    private val line = BlockOutcome.line(BlockOutcomeTally(progressing = 4, flat = 1, down = 1))!!

    /** 18 sessions on 18 days in 29 days: 4.3/week, and 2.7 rest days/week that no longer show. */
    private val fourWeeks = TrainingFrequency(
        sessionsPerWeek = 18 * 7f / 29f,
        restDaysPerWeek = 11 * 7f / 29f,
        sessions = 18,
        trainingDays = 18,
        restDays = 11,
        daysElapsed = 29
    )

    private val adherence = RpeAdherenceTrend(
        current = RpeAdherence(percent = 62, onTarget = 31, rated = 50, total = 58, avgDeviation = 0.4f),
        previous = RpeAdherence(percent = 58, onTarget = 29, rated = 50, total = 55, avgDeviation = 0.6f)
    )

    /**
     * The two FALLING lifts, worst first.
     *
     * BL-Q1 (owner, 2026-08-19): a flat lift no longer reaches this list, so the fixture cannot
     * hold one and still describe what the card is handed. The verdict line above still counts it.
     */
    private val twoLifts = listOf(
        BlockLift(exerciseId = 2L, name = "Squat", status = StagnationStatus.REGRESSING),
        BlockLift(exerciseId = 1L, name = "Bench Press", status = StagnationStatus.SLOWING)
    )

    private fun render(
        blockOutcome: String? = line,
        frequency: TrainingFrequency? = fourWeeks,
        rpe: RpeAdherenceTrend = adherence,
        duration: SessionDuration? = SessionDuration(59, 10, 18),
        periodWeeks: Int = 4,
        blockLifts: List<BlockLift> = emptyList(),
        onSelectLift: (Long) -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        OverallCard(
                            blockOutcome = blockOutcome,
                            frequency = frequency,
                            rpe = rpe,
                            duration = duration,
                            periodWeeks = periodWeeks,
                            blockLifts = blockLifts,
                            onSelectLift = onSelectLift,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                        )
                    }
                }
            }
        }
    }

    private fun assertAbsent(text: String) =
        compose.onAllNodesWithText(text, substring = true).assertCountEquals(0)

    @Test
    fun `AC1 - the card carries the title Overall and the verdict inside it`() {
        render()
        compose.onNodeWithText("Overall").assertExists()
        compose.onNodeWithText(line).assertExists()
    }

    @Test
    fun `AC3 - the verdict's string is the one the domain builds, character for character`() {
        // The card must not decorate, prefix or re-case it. `BlockOutcomeTest` owns what the string
        // says; this owns that the card prints exactly that and nothing else.
        render()
        compose.onNodeWithText(line, substring = false).assertExists()
    }

    @Test
    fun `OC-02 - rest days are gone, in both the rate and the raw count`() {
        render()

        assertAbsent("Rest")
        // 11 * 7 / 29 = 2.66 -> "2.7". The rate is what made the tile look like an independent
        // figure; the count "11 in 29 days" is what put 29 on the card twice.
        assertAbsent("2.7")
        assertAbsent("11 in")
    }

    @Test
    fun `AC2 - the days figure appears once, not once per row`() {
        render()
        compose.onAllNodesWithText("29${nbsp}days", substring = true).assertCountEquals(1)
    }

    @Test
    fun `AC5 - under seven days the row shows the raw count and no weekly rate`() {
        // Two sessions in the first three days of a window is 4.7/week if you multiply it up. The
        // card must not: `tooShortToRate` is the guard, and this is the shipping proof that the
        // guard reaches the screen rather than only the domain.
        render(
            frequency = TrainingFrequency(
                sessionsPerWeek = 2 * 7f / 3f,
                restDaysPerWeek = 1 * 7f / 3f,
                sessions = 2,
                trainingDays = 2,
                restDays = 1,
                daysElapsed = 3
            )
        )

        compose.onNodeWithText("2${nbsp}sessions", substring = true).assertExists()
        compose.onNodeWithText("in 3${nbsp}days", substring = true).assertExists()
        assertAbsent("/week")
    }

    @Test
    fun `a single session is not called sessions`() {
        render(
            frequency = TrainingFrequency(
                sessionsPerWeek = 7f / 3f,
                restDaysPerWeek = 2 * 7f / 3f,
                sessions = 1,
                trainingDays = 1,
                restDays = 2,
                daysElapsed = 3
            )
        )
        compose.onNodeWithText("1${nbsp}session", substring = false).assertExists()
    }

    @Test
    fun `AC6 - the duration row is absent below its coverage threshold`() {
        // 4 of 18 is 22%. The window still has a mean; it is not one that describes the period.
        render(duration = SessionDuration(averageMinutes = 59, timedSessions = 4, totalSessions = 18))

        assertAbsent("Duration")
        assertAbsent("59")
    }

    @Test
    fun `AC6 - the duration row states what the mean rests on, without restating the period total`() {
        render(duration = SessionDuration(averageMinutes = 59, timedSessions = 10, totalSessions = 18))

        compose.onNodeWithText("Duration").assertExists()
        compose.onNodeWithText("59${nbsp}min", substring = true).assertExists()
        compose.onNodeWithText("10${nbsp}timed sessions", substring = true).assertExists()
        // "10 of 18" would be OC-02's fault one row down: the Trained row already carries 18.
        assertAbsent("10 of 18")
    }

    @Test
    fun `state-gap - no sessions in the period says so instead of vanishing`() {
        render(frequency = null, rpe = RpeAdherenceTrend(null, null), duration = null)

        compose.onNodeWithText("No sessions in this period").assertExists()
        compose.onNodeWithText("No sets logged in this period").assertExists()
    }

    @Test
    fun `state-gap - sets logged without an RPE keep their own wording`() {
        render(
            rpe = RpeAdherenceTrend(
                current = RpeAdherence(percent = 0, onTarget = 0, rated = 0, total = 58, avgDeviation = null),
                previous = null
            )
        )
        compose.onNodeWithText("No RPE logged on this period's 58", substring = true).assertExists()
    }

    @Test
    fun `state-gap - no verdict still leaves the rows`() {
        // `blockOutcome` is null on a program with no lift that has a baseline. The card used to be
        // the line, so it disappeared with it; now the figures under it must survive.
        render(blockOutcome = null)

        assertAbsent("lifts progressing")
        compose.onNodeWithText("Trained").assertExists()
        compose.onNodeWithText("RPE on target").assertExists()
    }

    @Test
    fun `OC-05 - no abbreviation on the card needs explaining`() {
        render()

        // The tiles said "pp" and "RPE points" under "Avg vs plan" / "vs prev 4w", because a third
        // of a card is narrow. A row is not.
        assertAbsent("pp")
        assertAbsent("prev 4w")
        compose.onNodeWithText("percentage points", substring = true).assertExists()
        compose.onNodeWithText("RPE points vs plan", substring = true).assertExists()
    }

    @Test
    fun `BL-Q2 - the list is collapsed until asked for`() {
        // BL-Q2 (owner, 2026-08-19). The count answers "how many" without the tap; the tap is only
        // ever about which. Asserting the names are ABSENT first is the half that would rot
        // silently if the default flipped back.
        render(blockLifts = twoLifts)

        assertAbsent("Squat")
        compose.onNodeWithText("falling", substring = true).assertExists()
    }

    @Test
    fun `BL-02 - the lifts behind the verdict are named on the card, each with its word`() {
        render(blockLifts = twoLifts)
        compose.onNodeWithText("falling", substring = true).performClick()

        compose.onNodeWithText("Squat").assertExists()
        compose.onNodeWithText("Bench Press").assertExists()
        // "down" also appears inside the verdict string, so the rows' own words are counted rather
        // than merely found: one per row plus the line's own.
        compose.onAllNodesWithText("down", substring = true).assertCountEquals(3)
        // BL-Q1: the verdict still says "1 flat" and no row does.
        compose.onAllNodesWithText("flat", substring = true).assertCountEquals(1)
    }


    @Test
    fun `AC4 - all lifts progressing leaves no list and no placeholder`() {
        render(
            blockOutcome = BlockOutcome.line(BlockOutcomeTally(progressing = 6))!!,
            blockLifts = emptyList()
        )

        compose.onNodeWithText("6 of 6 lifts progressing").assertExists()
        // Not "No lifts falling behind", not an empty framed area. The verdict already says it.
        assertAbsent("No lift")
        assertAbsent("none")
    }

    @Test
    fun `BL-Q4 - a lift row opens the lift it names`() {
        var opened: Long? = null
        render(blockLifts = twoLifts, onSelectLift = { opened = it })

        compose.onNodeWithText("falling", substring = true).performClick()
        compose.onNodeWithText("Bench Press").performClick()

        assertEquals(1L, opened)
    }

    @Test
    fun `AC2 - the card cannot name a lift the verdict did not judge`() {
        // The card renders what it is given, so this pins the contract at the seam rather than
        // re-testing the domain: an unjudged lift never reaches `blockLifts`, and the card has no
        // second source for one. `BlockLiftsTest` owns the filter itself.
        render(blockLifts = emptyList())

        // The one "flat" on the card is the verdict's own, not a row.
        compose.onAllNodesWithText("flat", substring = true).assertCountEquals(1)
        compose.onNodeWithText(line).assertExists()
    }

    @Test
    fun `OC-05 - with no earlier window the row says so rather than printing a zero change`() {
        render(
            rpe = RpeAdherenceTrend(current = adherence.current, previous = null),
            periodWeeks = 12
        )
        compose.onNodeWithText("no previous 12${nbsp}weeks to compare", substring = true).assertExists()
    }
}
