package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.ExerciseGridCard
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.program.create.ExerciseSlotCard
import com.example.mymenuapp.ui.screens.training.program.create.ExerciseSlotDraft
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.Json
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
class ProgressionPresetTagScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val slot = ExerciseSlotDraft(
        id = 101L,
        exerciseId = 1L,
        exerciseName = "Squat",
        equipment = "BARBELL",
        sets = "3",
        reps = "5",
        weight = "140",
        rpe = "8.0",
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
        primaryMuscles = listOf(MuscleGroup.QUADS)
    )

    private val workoutCard = ExerciseWithSets(
        clientId = "ex_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 1L,
            workoutId = 10L,
            order = 0,
            targetSets = 1,
            targetReps = 5,
            targetWeight = 140.0
        ),
        template = Exercise(
            id = 1L,
            name = "Squat",
            isCustom = false,
            equipment = EquipmentType.BARBELL
        ),
        sets = persistentListOf(
            SetInput(
                id = 1001L,
                plannedExerciseId = 101L,
                setNumber = 1,
                weight = 140.0,
                reps = 5,
                volume = 700.0,
                estimated1RM = 163.0
            )
        ),
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT
    )

    @Test
    fun `preset tag in cards light`() = capture("progression-preset-tag-light", dark = false)

    @Test
    fun `preset tag in cards dark`() = capture("progression-preset-tag-dark", dark = true)

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { PresetTagCards() }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Composable
    private fun PresetTagCards() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardCaption("Program builder card")
                ExerciseSlotCard(
                    slot = slot,
                    dayName = "Day 1",
                    blockPreview = null,
                    jsonParser = jsonParser,
                    dragHandleModifier = null,
                    onCellTap = {},
                    onSwipeStep = { _, _ -> },
                    onUpdatePreset = {},
                    onSetDoubleProgressionRange = { _, _ -> },
                    onSaveCustom = { _, _, _, _ -> },
                    onRemove = {},
                    onSaveNotes = {},
                    onFetchHistoryNotes = { emptyList() },
                    today = LocalDate.of(2026, 10, 28)
                )
                Spacer(Modifier.height(8.dp))
                CardCaption("Workout library card")
                ExerciseGridCard(
                    item = workoutCard,
                    activeFocusTarget = null,
                    isExpanded = true,
                    onToggleExpand = {},
                    activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
                    onCellTap = { _, _, _, _ -> },
                    onLogSet = { _, _ -> },
                    onUpdateSet = { _, _, _, _ -> },
                    onSwap = {},
                    onAddSet = {},
                    onDeleteSet = {},
                    onDeleteExercise = {},
                    onSaveNotes = {},
                    today = LocalDate.of(2026, 10, 28)
                )
            }
        }
    }

    @Composable
    private fun CardCaption(text: String) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
