package com.example.mymenuapp.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.KeyLiftE1rmTrend
import com.example.mymenuapp.ui.screens.analytics.PrRow
import com.example.mymenuapp.ui.screens.analytics.ProgressContent
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Dates are pinned so the PR column never renders a different day twice. */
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
        keyLiftPrs = listOf(
            ActualRepPr(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                weightKg = 100.0,
                reps = 8,
                rpe = 8f,
                date = today.minusDays(4)
            ),
            ActualRepPr(
                exerciseId = 2L,
                exerciseName = "Back Squat",
                weightKg = 130.0,
                reps = 6,
                rpe = 8f,
                date = today.minusDays(2)
            ),
            ActualRepPr(
                exerciseId = 3L,
                exerciseName = "Deadlift",
                weightKg = 160.0,
                reps = 5,
                rpe = 9f,
                date = today.minusDays(11)
            )
        ),
        keyLiftE1rm = mapOf(
            1L to KeyLiftE1rmTrend(listOf(121f, 122f, 124f, 125f)),
            2L to KeyLiftE1rmTrend(listOf(149.5f, 152f, 156f)),
            3L to KeyLiftE1rmTrend(listOf(185f, 185f))
        ),
        hardSets = 412,
        recentPrs = listOf(
            PrRow(
                exerciseId = 2L,
                exerciseName = "Back Squat",
                date = today.minusDays(2),
                weight = 130.0,
                reps = 6,
                gain = 6.5,
                bodyweightMultiple = 1.58
            ),
            PrRow(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                date = today.minusDays(4),
                weight = 100.0,
                reps = 8,
                gain = 4.0,
                bodyweightMultiple = 1.21
            ),
            PrRow(
                exerciseId = 4L,
                exerciseName = "Barbell Row",
                date = today.minusDays(11),
                weight = 80.0,
                reps = 10,
                gain = 2.5,
                bodyweightMultiple = null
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
            weighInY = listOf(83.2f, 82.4f)
        )
    )

    @Composable
    private fun Content() {
        ProgressContent(
            uiState = uiState,
            onSelectPeriod = {},
            onNavigateToAiExport = { _, _ -> },
            onOpenSettings = {}
        )
    }

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { Content() }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `progress light`() = capture("progress-screen-light", dark = false)

    @Test
    fun `progress dark`() = capture("progress-screen-dark", dark = true)
}
