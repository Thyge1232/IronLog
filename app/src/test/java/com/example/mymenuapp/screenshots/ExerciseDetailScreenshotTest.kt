package com.example.mymenuapp.screenshots

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailSheet
import com.example.mymenuapp.ui.screens.analytics.buildExerciseDetail
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ExerciseDetailScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 20)

    private val detail = buildExerciseDetail(
        exerciseId = 1L,
        exerciseName = "Bench Press",
        sets = listOf(
            RawPrSet(1L, "Bench Press", 115.0, 1, 9.5f, today.minusWeeks(10), 1),
            RawPrSet(1L, "Bench Press", 95.0, 8, 8f, today.minusWeeks(6), 1),
            RawPrSet(1L, "Bench Press", 102.5, 5, 8f, today.minusWeeks(4), 1),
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

    @Test
    fun `exercise detail interactive light`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/exercise-detail-interactive-light.png")
    }

    @Test
    fun `exercise detail interactive dark`() {
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/exercise-detail-interactive-dark.png")
    }

    @Test
    fun `metric switcher switches chart series and preserves #133 e1RM assumption`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
            }
        }

        compose.onNodeWithText("e1RM").assertIsSelected()
        compose.onNodeWithText("e1RM (no RPE = 8) · last 12 weeks").assertExists()

        compose.onNodeWithText("Best set").performClick()
        compose.onNodeWithText("Best set · last 12 weeks").assertExists()

        compose.onNodeWithText("Max weight").performClick()
        compose.onNodeWithText("Max weight · last 12 weeks").assertExists()

        compose.onNodeWithText("Volume").performClick()
        compose.onNodeWithText("Session volume · last 12 weeks").assertExists()
    }

    @Test
    fun `sheet omits redundant Done button while preserving Edit exercise when provided`() {
        var edited = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(
                    detail = detail,
                    span = "12 weeks",
                    onEditExercise = { edited = true },
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithText("Done").assertDoesNotExist()
        compose.onNodeWithText("Edit exercise").performClick()
        assertTrue(edited)
    }

    @Test
    fun `sheet displays rep PRs, session history, and chart scrub tooltip`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(detail = detail, span = "all time", onDismiss = {})
            }
        }

        compose.onNodeWithText("e1RM (no RPE = 8) · all time").assertExists()
        compose.onNodeWithContentDescription("e1RM chart with 5 sessions").performClick()
        compose.onNodeWithText("22 Sep 2026").assertExists()

        compose.onNodeWithText("Rep PRs").assertExists()
        compose.onNodeWithText("1RM").assertExists()
        compose.onNodeWithText("115\u00A0kg").assertExists()
        compose.onNodeWithText("Session history").performScrollTo().assertExists()
    }

    @Test
    fun `chart exposes TalkBack progress range and SetProgress scrubbing`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(detail = detail, span = "12 weeks", onDismiss = {})
            }
        }

        val chartNode = compose.onNodeWithContentDescription("e1RM chart with 5 sessions")
        val semantics = chartNode.fetchSemanticsNode().config
        assertTrue(SemanticsProperties.ProgressBarRangeInfo in semantics)
        assertEquals(
            ProgressBarRangeInfo(current = 4f, range = 0f..4f, steps = 3),
            semantics[SemanticsProperties.ProgressBarRangeInfo]
        )

        chartNode.performSemanticsAction(SemanticsActions.SetProgress) { action ->
            action(1f)
        }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("8 Sep 2026").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `tapping historical session dismisses sheet and navigates to workout date`() {
        var dismissed = false
        var navigatedDate: LocalDate? = null
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                ExerciseDetailSheet(
                    detail = detail,
                    span = "12 weeks",
                    onDismiss = { dismissed = true },
                    onNavigateToWorkoutDate = { navigatedDate = it }
                )
            }
        }

        compose.onNodeWithText("Session history").performScrollTo()
        val latestSessionLabel = "Fri 16 Oct 2026"
        compose.onNode(hasText(latestSessionLabel) and hasClickAction())
            .performScrollTo()
            .performClick()

        assertTrue(dismissed)
        assertEquals(today.minusDays(4), navigatedDate)
    }
}
