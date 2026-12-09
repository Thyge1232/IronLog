package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class EditExerciseDeleteTest {

    @get:Rule
    val compose = createComposeRule()

    private fun repository(): ExerciseRepository {
        val repository = mockk<ExerciseRepository>(relaxed = true)
        coEvery { repository.getExerciseById(5L) } returns Exercise(
            id = 5L,
            name = "Bench Press",
            primaryMuscles = listOf(MuscleGroup.CHEST),
            isCustom = false
        )
        return repository
    }

    private fun render(repository: ExerciseRepository, onBack: () -> Unit) {
        val viewModel = EditExerciseViewModel(
            repository,
            SavedStateHandle(),
            mockk<ExerciseDao>(relaxed = true)
        )
        compose.setContent {
            IronLogTheme {
                EditExerciseScreen(
                    exerciseId = 5L,
                    onBack = onBack,
                    onSaved = {},
                    viewModel = viewModel
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Delete exercise").performClick()
        compose.waitForIdle()
    }

    // R9:DS-012 — sletningen sker straks, uden dialog; uden et bibliotek bagved bærer editoren Undo.
    @Test
    fun `delete runs straight from the overflow and offers undo by name`() {
        val repository = repository()
        var backed = false

        render(repository) { backed = true }

        coVerify(exactly = 1) { repository.softDeleteExercise(5L) }
        compose.onAllNodesWithText("Delete exercise?").assertCountEquals(0)
        compose.onNodeWithText("Bench Press removed").assertExists()
        compose.onNodeWithText("Undo").assertExists()
        assertFalse("editoren skal blive stående, så Undo kan nås", backed)
    }

    @Test
    fun `undo restores the exercise`() {
        val repository = repository()

        render(repository) {}

        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()

        coVerify(exactly = 1) { repository.restoreExercise(5L) }
    }
}
