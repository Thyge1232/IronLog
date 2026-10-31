package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class EditExerciseDeleteTest {

    @get:Rule
    val compose = createComposeRule()

    // R8:LOGIC-015
    @Test
    fun `a completed delete leaves the screen without an undo snackbar`() {
        val repository = mockk<ExerciseRepository>(relaxed = true)
        coEvery { repository.getExerciseById(5L) } returns Exercise(
            id = 5L,
            name = "Bench Press",
            primaryMuscles = listOf(MuscleGroup.CHEST),
            isCustom = false
        )
        val viewModel = EditExerciseViewModel(repository, SavedStateHandle())
        var backed = false

        compose.setContent {
            IronLogTheme {
                EditExerciseScreen(
                    exerciseId = 5L,
                    onBack = { backed = true },
                    onSaved = {},
                    viewModel = viewModel
                )
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false

        compose.runOnIdle { viewModel.confirmDelete() }
        compose.mainClock.advanceTimeBy(64)

        assertTrue("sletning skal føre tilbage uden at vente på en snackbar", backed)
        compose.onNodeWithText("Undo").assertDoesNotExist()
    }
}
