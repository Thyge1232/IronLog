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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.RpeAdherence
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.domain.SessionDuration
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the Overall card puts on screen — Key Lifts section, OC-02's removal, AC5's boundary, and the state-gaps.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class OverallCardTest {

    @get:Rule
    val compose = createComposeRule()

    private val nbsp = BlockOutcome.NBSP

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

    private fun render(
        keyLiftPrs: List<ActualRepPr> = emptyList(),
        onEditKeyLifts: () -> Unit = {},
        frequency: TrainingFrequency? = fourWeeks,
        rpe: RpeAdherenceTrend = adherence,
        duration: SessionDuration? = SessionDuration(59, 10, 18),
        periodWeeks: Int = 4,
        onSelectLift: (Long) -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        OverallCard(
                            keyLiftPrs = keyLiftPrs,
                            onEditKeyLifts = onEditKeyLifts,
                            frequency = frequency,
                            rpe = rpe,
                            duration = duration,
                            periodWeeks = periodWeeks,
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
    fun `AC1 - the card carries the title Overall and Key Lifts section`() {
        render()
        compose.onNodeWithText("Overall").assertExists()
        compose.onNodeWithText("Key Lifts").assertExists()
    }

    @Test
    fun `key lifts PRs are displayed with weight, reps and date`() {
        val prs = listOf(
            ActualRepPr(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                weightKg = 100.0,
                reps = 5,
                rpe = 9.0f,
                date = LocalDate.of(2026, 8, 15)
            )
        )
        render(keyLiftPrs = prs)
        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("100${nbsp}kg × 5", substring = true).assertExists()
        compose.onNodeWithText("@9", substring = true).assertExists()
        compose.onNodeWithText("Aug 15", substring = true).assertExists()
    }

    @Test
    fun `empty key lifts displays empty placeholder`() {
        render(keyLiftPrs = emptyList())
        compose.onNodeWithText("No key lifts selected", substring = true).assertExists()
    }

    @Test
    fun `tapping a key lift row opens the lift`() {
        var opened: Long? = null
        val prs = listOf(
            ActualRepPr(
                exerciseId = 42L,
                exerciseName = "Squat",
                weightKg = 140.0,
                reps = 3,
                rpe = null,
                date = LocalDate.of(2026, 8, 10)
            )
        )
        render(keyLiftPrs = prs, onSelectLift = { opened = it })
        compose.onNodeWithText("Squat").performClick()
        assertEquals(42L, opened)
    }

    @Test
    fun `tapping edit button opens key lift picker`() {
        var clicked = false
        render(onEditKeyLifts = { clicked = true })
        compose.onNodeWithContentDescription("Edit key lifts").performClick()
        assertTrue(clicked)
    }

    @Test
    fun `OC-02 - rest days are gone, in both the rate and the raw count`() {
        render()

        assertAbsent("Rest")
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
    fun `OC-05 - no abbreviation on the card needs explaining`() {
        render()

        assertAbsent("pp")
        assertAbsent("prev 4w")
        compose.onNodeWithText("percentage points", substring = true).assertExists()
        compose.onNodeWithText("RPE points vs plan", substring = true).assertExists()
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
