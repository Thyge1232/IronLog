package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExerciseWithSetsManual
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.WeeklyVolumeData
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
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
import kotlinx.serialization.json.Json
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

    // Produced by the real AiReportEngine so the golden shows the text users actually copy.
    private val aiPrompt: String = AiReportEngine(Json { ignoreUnknownKeys = true }).generatePrompt(
        workouts = listOf(
            WorkoutWithExercisesAndSetsManual(
                workout = PlannedWorkout(
                    id = 1L, scheduledDate = LocalDate.of(2026, 10, 24), programId = 1L, dayId = 1L,
                    dayType = null, isCompleted = true
                ),
                exercises = listOf(
                    ExerciseWithSetsManual(
                        exercise = PlannedExercise(
                            id = 1L, exerciseId = 1L, workoutId = 1L, order = 0,
                            targetSets = 2, targetReps = 5
                        ),
                        exerciseName = "Bench Press",
                        sets = listOf(
                            SetInput(
                                id = 1L, plannedExerciseId = 1L, setNumber = 1, reps = 5, rpe = 8f,
                                weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7
                            ),
                            SetInput(
                                id = 2L, plannedExerciseId = 1L, setNumber = 2, reps = 5, rpe = 8.5f,
                                weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7
                            )
                        )
                    )
                )
            )
        ),
        config = ExportConfig(
            includedMetrics = setOf(MetricType.Volume, MetricType.Program_CTX),
            dateRange = LocalDate.of(2026, 9, 28) to LocalDate.of(2026, 10, 26)
        ),
        activeProgram = AiReportEngine.ActiveProgramContext(
            name = "Upper/Lower", blockType = BlockType.ACCUMULATION, week = 2
        ),
        weeklyVolume = mapOf(
            202643 to WeeklyVolumeData(
                muscleVolumes = mapOf(MuscleGroup.CHEST to 8.0),
                secondaryVolumes = mapOf(MuscleGroup.TRICEPS to 3.0),
                avgRpe = 8f
            )
        ),
        muscleTargets = mapOf(MuscleGroup.CHEST to 12),
        baselineTargets = mapOf(MuscleGroup.CHEST to 12),
        today = today
    ).first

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
