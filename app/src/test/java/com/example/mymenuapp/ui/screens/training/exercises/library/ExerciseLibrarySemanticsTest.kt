package com.example.mymenuapp.ui.screens.training.exercises.library

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class ExerciseLibrarySemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun meta(
        id: Long,
        name: String,
        muscle: MuscleGroup = MuscleGroup.CHEST,
        equipment: EquipmentType? = null,
        brand: String? = null
    ) = ExerciseWithMeta(
        exercise = Exercise(
            id = id,
            name = name,
            primaryMuscles = listOf(muscle),
            equipment = equipment,
            brand = brand
        ),
        lastWeight = null,
        lastReps = null
    )

    @Test
    fun `exercise library row exposes exercise specific more options description`() {
        val exerciseName = "Barbell Bench Press"
        val item = meta(id = 1L, name = exerciseName, muscle = MuscleGroup.CHEST)

        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseLibraryRow(
                        meta = item,
                        selectionMode = false,
                        isSelected = false,
                        isFavorite = false,
                        onToggleFavorite = {},
                        onEdit = {},
                        onDelete = {},
                        onLongClick = {},
                        onClick = {}
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("More options for Barbell Bench Press").assertIsDisplayed()
    }

    @Test
    fun `edit exercise screen target muscle chips carry primary secondary and not selected stateDescription`() {
        val editState = EditExerciseUiState(
            isLoading = false,
            name = "Incline Smith Press",
            primaryMuscle = MuscleGroup.CHEST,
            secondaryMuscles = setOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
            equipment = EquipmentType.MACHINE,
            brand = "Hammer Strength",
            preferredIncrementKg = 5.0f,
            originalIsCustom = true
        )

        val viewModel = mockk<EditExerciseViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(editState)

        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    EditExerciseScreen(
                        exerciseId = 42L,
                        onBack = {},
                        onSaved = {},
                        viewModel = viewModel
                    )
                }
            }
        }

        // Primary muscle chip: Chest
        compose.onNode(
            hasText("Chest", substring = true) and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Primary muscle")
        ).assertExists()

        // Secondary muscle chip: Shoulders
        compose.onNode(
            hasText("Shoulders", substring = true) and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Secondary muscle")
        ).assertExists()

        // Secondary muscle chip: Triceps
        compose.onNode(
            hasText("Triceps", substring = true) and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Secondary muscle")
        ).assertExists()

        // Not selected muscle chip: Biceps
        compose.onNode(
            hasText("Biceps", substring = true) and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not selected")
        ).assertExists()
    }
}
