package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.analytics.CustomDateRangeSheet
import com.example.mymenuapp.ui.screens.analytics.FullPromptSheet
import com.example.mymenuapp.ui.screens.analytics.MetricHelpSheet
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.TimeZone

// Sheet i eget vindue: captureScreenRoboImage som MuscleTargetEditorSheetScreenshotTest.
// Alle datoer er faste; arkenes egne composables kaldes direkte uden vaertskaerm.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SheetCoverageScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val originalTimeZone = TimeZone.getDefault()

    private val today = LocalDate.of(2026, 10, 26)

    private val historyNotes = listOf(
        "Fri, Oct 23, 2026" to "Pause reps felt crisp; the 2.5 kg jump stayed clean.",
        "Fri, Oct 16, 2026" to "Elbow flared on the last set — reset the setup cue."
    )

    private val aiPrompt = """
        You are an experienced strength coach analysing my training export.

        ### ATHLETE
        - 4 sessions/week: Push, Pull, Legs, Upper
        - Block: Accumulation, week 2 of 5

        ### DATA WINDOW
        - Period: 2026-09-28 to 2026-10-26
        - Granularity: per session
        - Metrics: volume, strength trend, recovery, program context, notes

        ### TRAINING LOG
        ## 2026-10-24
        Bench Press 100 kg x 5 @8
        ## 2026-10-22
        Back Squat 140 kg x 3 @9

        ### WHAT I NEED
        1. Flag exercises where e1RM has stalled for 3+ sessions.
        2. Compare weekly hard-set counts per muscle against block targets.
        3. Recommend at most three changes for next week with the evidence row for each.

        Reply with a short summary, a findings table, then the three changes.
    """.trimIndent()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `exercise-notes-light`() = captureExerciseNotes("exercise-notes-light", dark = false)

    @Test
    fun `exercise-notes-dark`() = captureExerciseNotes("exercise-notes-dark", dark = true)

    @Test
    fun `metric-help-light`() = capture("metric-help-light", dark = false) {
        MetricHelpSheet(onDismiss = {})
    }

    @Test
    fun `metric-help-dark`() = capture("metric-help-dark", dark = true) {
        MetricHelpSheet(onDismiss = {})
    }

    @Test
    fun `full-prompt-light`() = capture("full-prompt-light", dark = false) {
        FullPromptSheet(prompt = aiPrompt, onDismiss = {}, onCopy = {})
    }

    @Test
    fun `full-prompt-dark`() = capture("full-prompt-dark", dark = true) {
        FullPromptSheet(prompt = aiPrompt, onDismiss = {}, onCopy = {})
    }

    @Test
    fun `custom-date-range-light`() = captureDateRange("custom-date-range-light", dark = false)

    @Test
    fun `custom-date-range-dark`() = captureDateRange("custom-date-range-dark", dark = true)

    private fun captureExerciseNotes(name: String, dark: Boolean) = capture(name, dark) {
        ExerciseNotesSheet(
            exerciseName = "Barbell Bench Press",
            initialNotes = "3-1-1 tempo, pinky on the ring.\nLeft shoulder stable — keep this setup.",
            exerciseId = 1042L,
            onDismiss = {},
            onSaveNotes = {},
            onFetchHistoryNotes = { historyNotes }
        )
    }

    private fun captureDateRange(name: String, dark: Boolean) = capture(name, dark) {
        CustomDateRangeSheet(
            initialRange = LocalDate.of(2026, 9, 28) to today,
            isPresetRange = false,
            today = today,
            onConfirm = { _, _ -> },
            onDismiss = {}
        )
    }
}
