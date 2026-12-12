package com.example.mymenuapp.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.BodyweightSheetState
import com.example.mymenuapp.ui.screens.analytics.BodyweightTrendPoint
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailSheet
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailState
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.ui.screens.analytics.buildExerciseDetail
import com.example.mymenuapp.ui.screens.analytics.ExerciseOption
import com.example.mymenuapp.ui.screens.analytics.KeyLiftE1rmTrend
import com.example.mymenuapp.ui.screens.analytics.KeyLiftPickerSheet
import com.example.mymenuapp.ui.screens.analytics.KeyLiftRow
import com.example.mymenuapp.ui.screens.analytics.LogBodyweightSheet
import com.example.mymenuapp.ui.screens.analytics.MuscleVolumeProgressRow
import com.example.mymenuapp.ui.screens.analytics.PrRow
import com.example.mymenuapp.ui.screens.analytics.ProgressContent
import com.example.mymenuapp.ui.screens.analytics.ProgressLens
import com.example.mymenuapp.ui.screens.analytics.RecoveryCheckInEntry
import com.example.mymenuapp.ui.screens.analytics.RecoveryTrendSummary
import com.example.mymenuapp.ui.screens.analytics.deltaSignalRole
import com.example.mymenuapp.ui.screens.analytics.sparklineFractions
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.SignalRole
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Dates are pinned so the PR column never renders a different day twice. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgressScreenScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 20)

    private val uiState = AnalyticsUiState(
        selectedPeriod = ChartPeriod.LAST_12_WEEKS,
        today = today,
        keyLifts = listOf(
            KeyLiftRow(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                topSet = ActualRepPr(
                    exerciseId = 1L,
                    exerciseName = "Bench Press",
                    weightKg = 100.0,
                    reps = 8,
                    rpe = 8f,
                    date = today.minusDays(4)
                ),
                trend = KeyLiftE1rmTrend(listOf(121f, 122f, 124f, 125f)),
                relativeTrend = KeyLiftE1rmTrend(listOf(1.48f, 1.49f, 1.51f, 1.52f))
            ),
            KeyLiftRow(
                exerciseId = 2L,
                exerciseName = "Back Squat",
                topSet = ActualRepPr(
                    exerciseId = 2L,
                    exerciseName = "Back Squat",
                    weightKg = 130.0,
                    reps = 6,
                    rpe = 8f,
                    date = today.minusDays(2)
                ),
                trend = KeyLiftE1rmTrend(listOf(149.5f, 152f, 156f)),
                relativeTrend = KeyLiftE1rmTrend(listOf(1.82f, 1.85f, 1.90f))
            ),
            KeyLiftRow(
                exerciseId = 3L,
                exerciseName = "Deadlift",
                topSet = ActualRepPr(
                    exerciseId = 3L,
                    exerciseName = "Deadlift",
                    weightKg = 160.0,
                    reps = 5,
                    rpe = 9f,
                    date = today.minusDays(11)
                ),
                trend = KeyLiftE1rmTrend(listOf(185f, 185f)),
                relativeTrend = KeyLiftE1rmTrend(listOf(2.25f, 2.25f))
            ),
            KeyLiftRow(exerciseId = 5L, exerciseName = "Overhead Press", topSet = null)
        ),
        hardSets = 412,
        recentPrs = listOf(
            PrRow(
                exerciseId = 2L,
                exerciseName = "Back Squat",
                date = today.minusDays(2),
                weight = 130.0,
                reps = 6
            ),
            PrRow(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                date = today.minusDays(4),
                weight = 100.0,
                reps = 8
            ),
            PrRow(
                exerciseId = 4L,
                exerciseName = "Barbell Row",
                date = today.minusDays(11),
                weight = 80.0,
                reps = 10,
                isRecord = false
            )
        ),
        frequency = TrainingFrequency(
            sessionsPerWeek = 2.6f,
            restDaysPerWeek = 4.4f,
            sessions = 31,
            trainingDays = 28,
            restDays = 56,
            daysElapsed = 84
        ),
        relativeStrength = RelativeStrengthTrend(
            weighInX = listOf(0f, 84f),
            weighInY = listOf(83.2f, 82.4f),
            latestWeighInKg = 82.4f
        ),
        avgRpe = 8.2f,
        streakWeeks = 6,
        muscleVolumeRows = listOf(
            MuscleVolumeProgressRow(MuscleGroup.BACK, loggedSetsPerWeek = 10, targetWeeklySets = 10, totalHardSets = 120, status = VolumeRowStatus.IN_BAND),
            MuscleVolumeProgressRow(MuscleGroup.CHEST, loggedSetsPerWeek = 12, targetWeeklySets = 8, totalHardSets = 144, status = VolumeRowStatus.OVER),
            MuscleVolumeProgressRow(MuscleGroup.QUADS, loggedSetsPerWeek = 5, targetWeeklySets = 8, totalHardSets = 60, status = VolumeRowStatus.UNDER)
        ),
        bodyweightTrend = listOf(
            BodyweightTrendPoint(today.minusDays(21), rawKg = 83.2f, trendKg = 83.2f),
            BodyweightTrendPoint(today.minusDays(14), rawKg = 82.9f, trendKg = 83.0f),
            BodyweightTrendPoint(today.minusDays(7), rawKg = 82.6f, trendKg = 82.8f),
            BodyweightTrendPoint(today, rawKg = 82.4f, trendKg = 82.5f)
        ),
        recoverySummary = RecoveryTrendSummary(
            checkIns = listOf(
                RecoveryCheckInEntry(today.minusDays(4), sleepQuality = 4, lifeStress = 2, sessionFatigueRating = 7.5f),
                RecoveryCheckInEntry(today.minusDays(2), sleepQuality = 5, lifeStress = 3, sessionFatigueRating = 8.5f)
            ),
            avgSleep = 4.5f,
            avgStress = 2.5f,
            avgSessionFatigue = 8.0f
        )
    )

    private val emptyState = AnalyticsUiState(
        selectedPeriod = ChartPeriod.LAST_12_WEEKS,
        today = today
    )

    private val noWeighIns = uiState.copy(relativeStrength = RelativeStrengthTrend())

    private val exercises = listOf(
        ExerciseOption(id = 1L, name = "Bench Press", equipment = "Barbell"),
        ExerciseOption(id = 2L, name = "Back Squat", equipment = "Barbell"),
        ExerciseOption(id = 4L, name = "Barbell Row", equipment = "Barbell"),
        ExerciseOption(id = 5L, name = "Incline DB Press", equipment = "Dumbbell", brand = "Hammer Strength")
    )

    @Composable
    private fun Content(state: AnalyticsUiState) {
        ProgressContent(
            uiState = state,
            onSelectPeriod = {},
            onNavigateToAiExport = { _, _, _ -> },
            onOpenSettings = {}
        )
    }

    private fun capture(
        name: String,
        dark: Boolean,
        state: AnalyticsUiState = uiState,
        scrollTo: String? = null
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { Content(state) }
        }
        if (state.isLoading) {
            compose.mainClock.advanceTimeBy(350L)
        }
        scrollTo?.let {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(it))
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun captureSheet(name: String, dark: Boolean, sheet: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { sheet() }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    /** Én key lift med PR-badge og ingen PR-liste, så tavlens inline-badge er det eneste ekstra. */
    private fun capturePrInline(name: String, dark: Boolean) {
        val lift = uiState.keyLifts.first().copy(isPr = true)
        capture(
            name = name,
            dark = dark,
            state = uiState.copy(keyLifts = listOf(lift), recentPrs = emptyList()),
            scrollTo = "Key lifts"
        )
    }

    @Composable
    private fun BodyweightSample() {
        LogBodyweightSheet(
            date = today,
            today = today,
            latestKg = 82.4,
            onDismiss = {},
            onSave = {}
        )
    }

    @Composable
    private fun KeyLiftPickerSample() {
        KeyLiftPickerSheet(
            exercises = exercises,
            pinnedIds = setOf(1L, 2L),
            onTogglePinned = { _, _ -> },
            onDismiss = {}
        )
    }

    @Test
    fun `progress light`() = capture("progress-screen-light", dark = false)

    @Test
    fun `progress dark`() = capture("progress-screen-dark", dark = true)

    @Test
    fun `progress relative strength light`() = capture(
        "progress-screen-relative-light",
        dark = false,
        state = uiState.copy(isRelativeStrength = true)
    )

    @Test
    fun `progress relative strength dark`() = capture(
        "progress-screen-relative-dark",
        dark = true,
        state = uiState.copy(isRelativeStrength = true)
    )

    @Test
    fun `progress empty light`() =
        capture("progress-screen-empty-light", dark = false, state = emptyState)

    @Test
    fun `progress empty dark`() =
        capture("progress-screen-empty-dark", dark = true, state = emptyState)

    @Test
    fun `progress key lift PR inline light`() =
        capturePrInline("progress-key-lift-pr-light", dark = false)

    @Test
    fun `progress key lift PR inline dark`() =
        capturePrInline("progress-key-lift-pr-dark", dark = true)

    @Test
    fun `a failed load offers a retry instead of the empty state`() {
        var retried = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = emptyState.copy(loadFailed = true),
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onRetry = { retried = true }
                )
            }
        }

        compose.onNodeWithText("Could not load progress").assertExists()
        compose.onNodeWithText("No progress yet").assertDoesNotExist()
        compose.onNodeWithText("Retry").performClick()

        assertTrue("the failure screen must retry the read", retried)
    }

    @Test
    fun `progress empty offers both a workout and a weigh-in`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(emptyState) }
        }
        compose.onNodeWithText("Log a workout").assertExists()
        compose.onNodeWithText("Log bodyweight").assertExists()
        // R9:UX-027: uden historik fører coach-knappen til en eksport uden data.
        compose.onNodeWithText("Ask the coach", substring = true).assertDoesNotExist()
    }

    @Test
    fun `progress with history outside the period hides the coach when period has zero workouts`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(emptyState.copy(hasHistory = true)) }
        }
        compose.onNodeWithText("Nothing in this period").assertExists()
        compose.onNodeWithText("Ask the coach", substring = true).assertDoesNotExist()
    }

    @Test
    fun `progress with weigh-ins only hides the coach when period has zero workouts`() {
        val weighInOnly = AnalyticsUiState(
            today = today,
            isLoading = false,
            relativeStrength = RelativeStrengthTrend(
                weighInX = listOf(0f, 28f),
                weighInY = listOf(85f, 85f),
                latestWeighInKg = 86f
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(weighInOnly) }
        }
        compose.onNodeWithText("Ask the coach", substring = true).assertDoesNotExist()
    }

    // R9:DS-005: denne tilstand er det eneste sted, coach-knappen vises, så dens trin
    // (sekundær flade) kan kun måles på et billede.
    @Test
    fun `nothing in period light`() = capture(
        "progress-nothing-in-period-light",
        dark = false,
        state = emptyState.copy(hasHistory = true)
    )

    @Test
    fun `nothing in period dark`() = capture(
        "progress-nothing-in-period-dark",
        dark = true,
        state = emptyState.copy(hasHistory = true)
    )

    // R5:DS-002: Settings-indgangen er den samme gear-knap på alle faner.
    @Test
    fun `progress root tab exposes the shared Settings action`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(emptyState) }
        }
        compose.onNodeWithContentDescription("Settings").assertExists()
        compose.onAllNodesWithContentDescription("More options").assertCountEquals(0)
    }

    @Test
    fun `empty screen opens the weigh-in sheet`() {
        var requested = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = emptyState,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onOpenBodyweightSheet = { requested = true }
                )
            }
        }

        compose.onNodeWithText("Log bodyweight").performClick()

        assertTrue("the empty screen must offer a weigh-in", requested)
    }

    @Test
    fun `progress empty keeps the period chips`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(emptyState) }
        }
        ChartPeriod.entries.forEach { period ->
            compose.onNodeWithText(period.label).assertExists()
        }
    }

    @Test
    fun `pinned key lift without data shows a dash instead of zero`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Overhead Press"))

        compose.onNodeWithText("Overhead Press").assertExists()
        compose.onNodeWithContentDescription("No e1RM for Overhead Press").assertExists()
        compose.onNodeWithText("—").assertExists()
    }

    @Test
    fun `progress regression is neutral, not a danger signal`() {
        assertEquals(SignalRole.SUCCESS, deltaSignalRole(2.5f))
        assertEquals(SignalRole.NEUTRAL, deltaSignalRole(0f))
        assertEquals(SignalRole.NEUTRAL, deltaSignalRole(-2.5f))
    }

    @Test
    fun `progress sparkline uses each lift's own scale with minimum percentage y-span`() {
        val progression = sparklineFractions(listOf(100f, 105f, 115f, 120f))
        assertEquals(0f, progression.first(), 0.0001f)
        assertEquals(0.25f, progression[1], 0.0001f)
        assertEquals(1f, progression.last(), 0.0001f)

        val noise = sparklineFractions(listOf(100f, 101f))
        assertTrue(noise.last() - noise.first() < 0.25f)
    }

    @Test
    fun `progress sparkline keeps a flat lift on the middle line`() {
        assertEquals(listOf(0.5f, 0.5f), sparklineFractions(listOf(185f, 185f)))
    }

    @Test
    fun `progress flat lift shows exact zero delta without plus minus`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))
        compose.onNodeWithText("0\u00A0kg").assertExists()
        compose.onNodeWithText("±0\u00A0kg").assertDoesNotExist()
    }

    // #144.7: eksakt taldelta også inden for støjbåndet (ingen "~ flat").
    @Test
    fun `progress trend inside the noise band shows exact numeric delta`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))
        compose.onNodeWithText("+3\u00A0kg").assertExists()
        compose.onNodeWithText("+7\u00A0kg").assertExists()
        compose.onNodeWithText("~ flat").assertDoesNotExist()
    }

    // R9:UI-012
    @Test
    fun `progress e1RM delta outside the band is whole kg`() {
        val state = uiState.copy(
            keyLifts = listOf(
                uiState.keyLifts.first().copy(trend = KeyLiftE1rmTrend(listOf(100f, 101f, 110f, 120f)))
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(state) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))
        compose.onNodeWithText("+15\u00A0kg").assertExists()
        compose.onNodeWithText("+14.5\u00A0kg").assertDoesNotExist()
    }

    @Test
    fun `progress relative delta outside the band carries xBW`() {
        val state = uiState.copy(
            isRelativeStrength = true,
            keyLifts = listOf(
                uiState.keyLifts.first().copy(
                    relativeTrend = KeyLiftE1rmTrend(listOf(1.40f, 1.41f, 1.50f, 1.55f))
                )
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = true) { Content(state) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))
        compose.onNodeWithText("+0.12×BW").assertExists()
        compose.onNodeWithText("+0.12×").assertDoesNotExist()
    }

    // R9:LOGIC-028
    @Test
    fun `progress captions name the missing RPE assumption`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNodeWithText("e1RM · 12 weeks").assertExists()
    }

    @Test
    fun `relative captions name the missing RPE assumption`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState.copy(isRelativeStrength = true)) }
        }
        compose.onNodeWithText("×BW · 12 weeks").assertExists()
    }

    @Test
    fun `the exercise detail sheet names the missing RPE assumption`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
            }
        }
        compose.onNodeWithText("e1RM (no RPE = 8) · last 12 weeks").assertExists()
    }

    @Test
    fun `progress key lift names the set it shows and the 1-12 rep rule`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        // #14/#47 står: periodens færreste reps er sættet, så etiketten siger det i stedet for "top set".
        compose.onNodeWithText("8RM 100\u00A0kg").assertExists()
        compose.onNodeWithText("top set", substring = true).assertDoesNotExist()
        compose.onNodeWithText("No 1\u201312 rep set in period").assertExists()
    }

    @Test
    fun `progress empty records card names the 1-12 rep rule`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState.copy(recentPrs = emptyList())) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Best this period"))

        compose.onNodeWithText("No sets in 1\u201312 reps with load this period").assertExists()
        compose.onNodeWithText("No sets logged in period").assertDoesNotExist()
    }

    // R9:A11Y-007
    @Test
    fun `kg and xBW are selectable segments with 48 dp targets`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        compose.onNodeWithText("kg")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsSelected()
        compose.onNodeWithText("×BW")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertIsNotSelected()
    }

    @Test
    fun `xBW segment reports the selected relative mode`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState.copy(isRelativeStrength = true)) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        compose.onNodeWithText("×BW").assertIsSelected()
        compose.onNodeWithText("kg").assertIsNotSelected()
    }

    // R9:LOGIC-021
    @Test
    fun `relative row without sets shows a dash instead of asking for a weigh-in`() {
        val noSets = uiState.copy(
            isRelativeStrength = true,
            keyLifts = listOf(
                KeyLiftRow(exerciseId = 5L, exerciseName = "Overhead Press", topSet = null)
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(noSets) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Overhead Press"))

        compose.onNodeWithText("Log bodyweight to see").assertDoesNotExist()
        compose.onNodeWithContentDescription("No e1RM for Overhead Press").assertExists()
    }

    @Test
    fun `relative row with sets but no weigh-in asks for a weigh-in`() {
        val withoutWeighIn = uiState.copy(
            isRelativeStrength = true,
            keyLifts = listOf(
                uiState.keyLifts.first().copy(relativeTrend = KeyLiftE1rmTrend())
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(withoutWeighIn) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        compose.onNodeWithText("Log bodyweight to see").assertExists()
        // A11Y-007: linket er en 48 dp-knap, ikke 8×4 dp tekst.
        compose.onNodeWithText("Log bodyweight to see").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `progress records card carries the period caption and a badge only on record rows`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Best this period"))

        compose.onNodeWithText("best set · last 12 weeks").assertExists()
        compose.onNodeWithText("other exercises · best set").assertDoesNotExist()
        // #112: Barbell Row er periodens bedste uden all-time rekord, så kun 2 af 3 rækker har mærket.
        compose.onAllNodesWithContentDescription("Personal record").assertCountEquals(2)
    }

    @Test
    fun `progress key lift shows the PR badge inline when it is a personal record`() {
        val lift = uiState.keyLifts.first().copy(isPr = true)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Content(uiState.copy(keyLifts = listOf(lift), recentPrs = emptyList()))
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithContentDescription("Personal record").assertExists()
    }

    @Test
    fun `progress key lift without a PR hides the badge`() {
        val lift = uiState.keyLifts.first().copy(isPr = false)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Content(uiState.copy(keyLifts = listOf(lift), recentPrs = emptyList()))
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        compose.onNodeWithContentDescription("Personal record").assertDoesNotExist()
    }

    @Test
    fun `progress key lift name uses the tavle weight 650`() {
        val lift = uiState.keyLifts.first().copy(isPr = true)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Content(uiState.copy(keyLifts = listOf(lift), recentPrs = emptyList()))
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Bench Press", useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)

        assertEquals(FontWeight(650), layouts.first().layoutInput.style.fontWeight)
    }

    @Test
    fun `progress initial load shows skeleton instead of empty state`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(emptyState.copy(isLoading = true)) }
        }
        compose.mainClock.advanceTimeBy(350L)
        compose.onNodeWithContentDescription("Loading progress").assertExists()
        compose.onNodeWithText("No progress yet").assertDoesNotExist()
    }

    @Test
    fun `progress refresh keeps data and shows indicator`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState.copy(isLoading = true)) }
        }
        compose.onNodeWithContentDescription("Refreshing progress").assertExists()
        compose.onNodeWithText("Key lifts").assertExists()
        compose.onNodeWithText("No progress yet").assertDoesNotExist()
        // R9:UI-013: linjen under topbaren erstatter "Refreshing"-rækken, der skubbede listen.
        compose.onNodeWithText("Refreshing").assertDoesNotExist()
    }

    @Test
    fun `progress loading light`() = capture(
        "progress-screen-loading-light",
        dark = false,
        state = emptyState.copy(isLoading = true)
    )

    @Test
    fun `progress loading dark`() = capture(
        "progress-screen-loading-dark",
        dark = true,
        state = emptyState.copy(isLoading = true)
    )

    @Test
    fun `progress refresh light`() = capture(
        "progress-screen-refresh-light",
        dark = false,
        state = uiState.copy(isLoading = true)
    )

    @Test
    fun `progress refresh dark`() = capture(
        "progress-screen-refresh-dark",
        dark = true,
        state = uiState.copy(isLoading = true)
    )

    @Test
    fun `bodyweight sheet light`() =
        captureSheet("progress-bodyweight-sheet-light", dark = false) { BodyweightSample() }

    @Test
    fun `bodyweight sheet dark`() =
        captureSheet("progress-bodyweight-sheet-dark", dark = true) { BodyweightSample() }

    @Test
    fun `key lift picker light`() =
        captureSheet("progress-keylift-picker-light", dark = false) { KeyLiftPickerSample() }

    @Test
    fun `key lift picker dark`() =
        captureSheet("progress-keylift-picker-dark", dark = true) { KeyLiftPickerSample() }

    @Test
    fun `bodyweight without weigh-ins light`() =
        capture(
            "progress-bodyweight-empty-light",
            dark = false,
            state = noWeighIns,
            scrollTo = "Bodyweight"
        )

    @Test
    fun `bodyweight without weigh-ins dark`() =
        capture(
            "progress-bodyweight-empty-dark",
            dark = true,
            state = noWeighIns,
            scrollTo = "Bodyweight"
        )

    @Test
    fun `bodyweight tile is shown before the first weigh-in and requests the sheet`() {
        var requested = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = noWeighIns,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onOpenBodyweightSheet = { requested = true }
                )
            }
        }

        compose.onNode(hasScrollAction())
            .performScrollToNode(hasText("Bodyweight"))
        compose.onNodeWithText("Bodyweight").assertExists()
        // The pinned-but-empty key lift is still on screen above: match the KPI tile itself.
        compose.onNode(hasText("—") and hasText("Tap to log")).assertExists()
        compose.onNodeWithText("Tap to log").assertExists()

        compose.onNodeWithText("Bodyweight").performClick()

        assertTrue("the KPI tile must open the weigh-in sheet", requested)
    }

    // R7:LOGIC-013 / R8:LOGIC-001
    @Test
    fun `weigh-ins alone are progress and the KPI shows the newest raw reading`() {
        var opened = false
        val weighInOnly = AnalyticsUiState(
            today = today,
            isLoading = false,
            relativeStrength = RelativeStrengthTrend(
                weighInX = listOf(0f, 28f),
                weighInY = listOf(85f, 85f),
                latestWeighInKg = 86f
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = weighInOnly,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onOpenBodyweightSheet = { opened = true }
                )
            }
        }

        compose.onNodeWithText("No progress yet").assertDoesNotExist()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Bodyweight"))
        compose.onNodeWithText("86.0").assertExists()
        compose.onNodeWithText("Bodyweight").performClick()

        assertTrue("KPI-tile skal åbne vejningsskærmen", opened)
    }

    @Test
    fun `bodyweight sheet renders from the view model state`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Content(
                    uiState.copy(
                        bodyweightSheet = BodyweightSheetState(
                            date = today,
                            latestKg = 82.4,
                            isResolving = false
                        )
                    )
                )
            }
        }

        compose.onNodeWithText("Log bodyweight").assertExists()
    }

    @Test
    fun `bodyweight tile with data also requests the sheet`() {
        var requested = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = uiState,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onOpenBodyweightSheet = { requested = true }
                )
            }
        }

        compose.onNode(hasScrollAction())
            .performScrollToNode(hasText("Bodyweight"))
        compose.onNode(hasText("Bodyweight") and hasText("82.4") and hasText("\u00A0kg")).assertExists()
        compose.onNode(hasText("Bodyweight") and hasText("\u22120.8\u00A0kg")).assertExists()
        compose.onNodeWithText("\u22120.8\u00A0kg · 12 weeks").assertDoesNotExist()
        compose.onNodeWithText("Bodyweight").performClick()

        assertTrue("the KPI tile must open the weigh-in sheet", requested)
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `progress key lifts large font light`() =
        capture("progress-keylifts-large-font-light", dark = false, scrollTo = "Key lifts")

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `progress key lifts large font dark`() =
        capture("progress-keylifts-large-font-dark", dark = true, scrollTo = "Key lifts")

    @Test
    fun `key lifts section has a visible edit button`() {
        var pickerRequested = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = uiState,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onKeyLiftPickerVisibilityChange = { pickerRequested = it }
                )
            }
        }

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Edit"))
        compose.onNodeWithText("Edit")
            .assertExists()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue("the visible Edit button must open the key-lift picker", pickerRequested)
    }

    private val detail = buildExerciseDetail(
        exerciseId = 1L,
        exerciseName = "Bench Press",
        sets = listOf(
            RawPrSet(1L, "Bench Press", 95.0, 8, 8f, today.minusWeeks(6), 1),
            RawPrSet(1L, "Bench Press", 97.5, 8, 8f, today.minusWeeks(4), 1),
            RawPrSet(1L, "Bench Press", 100.0, 8, 8f, today.minusWeeks(2), 1),
            RawPrSet(1L, "Bench Press", 100.0, 8, 8f, today.minusDays(4), 1),
            RawPrSet(1L, "Bench Press", 100.0, 7, 9f, today.minusDays(4), 2)
        ),
        since = today.minusWeeks(12),
        slot = ExerciseSlot(
            id = 101L,
            workoutDayId = 1L,
            exerciseId = 1L,
            orderIndex = 0,
            targetSets = 3,
            targetReps = 6,
            targetRpe = 8f,
            targetWeight = 102.5
        )
    )

    // R9:LOGIC-020
    @Test
    fun `the exercise detail sheet plots the row's xBW days`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(
                    detail = ExerciseDetailState(
                        exerciseId = 1L,
                        exerciseName = "Bench Press",
                        isLoading = false,
                        e1rmSeries = listOf(121f, 125f)
                    ),
                    span = "12 weeks",
                    isRelativeStrength = true,
                    bodyweightKg = 82.4,
                    relativeSeries = listOf(1.40f, 1.60f),
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("1.60×BW").assertExists()
        compose.onNodeWithText("+0.20×BW").assertExists()
        compose.onNodeWithText("1.52×BW").assertDoesNotExist()
    }

    @Test
    fun `exercise detail sheet light`() =
        captureSheet("progress-exercise-detail-light", dark = false) {
            ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
        }

    @Test
    fun `exercise detail sheet dark`() =
        captureSheet("progress-exercise-detail-dark", dark = true) {
            ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
        }

    @Test
    fun `exercise detail sheet empty states say what is missing`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(
                    detail = ExerciseDetailState(1L, "Bench Press", isLoading = false),
                    span = "12 weeks",
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithText("No sets logged yet").assertExists()
        compose.onNodeWithText("No e1RM in this period").assertExists()
        compose.onNodeWithText("Not in your active program").assertExists()
    }

    @Test
    fun `tapping a key lift or a record row opens its detail sheet`() {
        val opened = mutableListOf<Pair<Long, String>>()
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = uiState,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onOpenExerciseDetail = { id, name -> opened += id to name }
                )
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))
        compose.onNodeWithText("Deadlift").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Barbell Row"))
        compose.onNodeWithText("Barbell Row").performClick()

        assertEquals(listOf(3L to "Deadlift", 4L to "Barbell Row"), opened)
    }

    @Test
    fun `history without sets in the period says so instead of no progress yet`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(emptyState.copy(hasHistory = true)) }
        }
        compose.onNodeWithText("Nothing in this period").assertExists()
        compose.onNodeWithText("No progress yet").assertDoesNotExist()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `kpi tiles stack at fontScale 1_5`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Hard sets"))
        val sessions = compose.onNodeWithText("Sessions").getUnclippedBoundsInRoot()
        val hard = compose.onNodeWithText("Hard sets").getUnclippedBoundsInRoot()
        assertTrue("tiles must sit above each other, not side by side", hard.top >= sessions.bottom)
        compose.onNodeWithText("RPE ≥ 7 or unrated", substring = true).assertExists()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `best this period rows use two lines at 2x so Bench Press is never clipped`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState.copy(keyLifts = emptyList())) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Best this period"))

        val nameNode = compose.onNodeWithText("Bench Press", useUnmergedTree = true)
        val setNode = compose.onNodeWithText("100\u00A0kg × 8", useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        nameNode.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        assertTrue("Bench Press må ikke klippes ved 2x", !layouts.first().isLineEllipsized(0))
        assertTrue(
            "Vægt × reps skal stå under øvelsesnavnet",
            setNode.getUnclippedBoundsInRoot().top >= nameNode.getUnclippedBoundsInRoot().bottom
        )
    }

    @Test
    fun `when bodyweight is missing, xBW is visible and tapping it opens bodyweight logging`() {
        var unlocked = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ProgressContent(
                    uiState = noWeighIns,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> },
                    onOpenBodyweightSheetWithHint = { unlocked = true }
                )
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        compose.onNodeWithText("×BW").assertExists().performClick()

        assertTrue("tapping ×BW without weigh-ins must open bodyweight logging", unlocked)
    }

    @Test
    fun `All period displays all-time captions without last prefix`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Content(uiState.copy(selectedPeriod = ChartPeriod.ALL))
            }
        }
        compose.onNodeWithText("All").assertIsSelected()
        compose.onNodeWithText("e1RM · all time").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Best this period"))
        compose.onNodeWithText("best set · all time").assertExists()
        compose.onNodeWithText("last all time", substring = true).assertDoesNotExist()
    }

    @Test
    fun `progress volume lens light`() = capture(
        name = "progress-volume-lens-light",
        dark = false,
        state = uiState.copy(selectedLens = ProgressLens.VOLUME)
    )

    @Test
    fun `progress volume lens dark`() = capture(
        name = "progress-volume-lens-dark",
        dark = true,
        state = uiState.copy(selectedLens = ProgressLens.VOLUME)
    )

    @Test
    fun `progress recovery lens light`() = capture(
        name = "progress-recovery-lens-light",
        dark = false,
        state = uiState.copy(selectedLens = ProgressLens.BODY_RECOVERY)
    )

    @Test
    fun `progress recovery lens dark`() = capture(
        name = "progress-recovery-lens-dark",
        dark = true,
        state = uiState.copy(selectedLens = ProgressLens.BODY_RECOVERY)
    )

    @Test
    fun `recovery lens hides check-in card when zero surveys logged`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Content(
                    uiState.copy(
                        selectedLens = ProgressLens.BODY_RECOVERY,
                        recoverySummary = RecoveryTrendSummary()
                    )
                )
            }
        }
        compose.onAllNodesWithText("Bodyweight").fetchSemanticsNodes().let {
            assertTrue(it.isNotEmpty())
        }
        compose.onAllNodesWithText("Recovery check-ins").assertCountEquals(0)
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `key lift unit toggle labels keep equal rendered font size at 2x`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) { Content(uiState) }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Key lifts"))

        val kgLayouts = mutableListOf<TextLayoutResult>()
        val xbwLayouts = mutableListOf<TextLayoutResult>()
        compose.onAllNodesWithText("kg")[0]
            .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(kgLayouts)
        compose.onAllNodesWithText("×BW")[0]
            .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(xbwLayouts)

        assertEquals(
            "kg and ×BW segments must share measured font size at 2x",
            kgLayouts.first().layoutInput.style.fontSize,
            xbwLayouts.first().layoutInput.style.fontSize
        )
    }
}
