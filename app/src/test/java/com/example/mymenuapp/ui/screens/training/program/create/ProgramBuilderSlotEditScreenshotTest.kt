package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

// Arket i eget vindue, som SheetCoverageScreenshotTest. Reps 8 kommer fra næste-pas-kilden i
// top-sæt-previewen; Sets-cellen beholder slottets 6 (R7:LOGIC-009).
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramBuilderSlotEditScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true }

    private val bench = ExerciseSlotDraft(
        id = 101L,
        exerciseId = 1L,
        exerciseName = "Bench Press",
        equipment = "BARBELL",
        sets = "1",
        reps = "6",
        weight = "102.5",
        rpe = "8.0",
        progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":6,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT
    )

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                var expanded by remember { mutableStateOf(false) }
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseSlotCard(
                        slot = bench,
                        dayName = "Push A",
                        blockPreview = null,
                        jsonParser = json,
                        dragHandleModifier = null,
                        onCellTap = {},
                        onSwipeStep = { _, _ -> },
                        onUpdatePreset = {},
                        onSetDoubleProgressionRange = { _, _ -> },
                        onSaveCustom = { _, _, _, _ -> },
                        onRemove = {},
                        onSaveNotes = {},
                        onFetchHistoryNotes = { emptyList() },
                        today = LocalDate.of(2026, 10, 29),
                        onFetchNextSessionReps = { 8 },
                        isExpanded = expanded,
                        onToggleExpand = { expanded = !expanded }
                    )
                }
            }
        }
        compose.onNodeWithText("Bench Press", substring = true).performClick()
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `slot edit next reps light`() = capture("program-builder-slot-edit-next-reps-light", dark = false)

    @Test
    fun `slot edit next reps dark`() = capture("program-builder-slot-edit-next-reps-dark", dark = true)
}
