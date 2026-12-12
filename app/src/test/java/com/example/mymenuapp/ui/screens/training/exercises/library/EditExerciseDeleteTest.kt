package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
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
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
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

    private fun repository(usageCount: Int = 2): ExerciseRepository {
        val repository = mockk<ExerciseRepository>(relaxed = true)
        every { repository.observeDistinctBrands() } returns flowOf(emptyList())
        coEvery { repository.getExerciseById(5L) } returns Exercise(
            id = 5L,
            name = "Bench Press",
            primaryMuscles = listOf(MuscleGroup.CHEST),
            isCustom = false
        )
        coEvery { repository.getExerciseUsageCount(5L) } returns usageCount
        return repository
    }

    private fun render(repository: ExerciseRepository, onBack: () -> Unit = {}) {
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
        compose.onAllNodes(hasContentDescription("More options"))[0].performClick()
        compose.onAllNodes(hasText("Delete exercise"))[0].performClick()
        compose.waitForIdle()
    }

    @Test
    fun `delete shows usage count confirmation dialog and preserves history notice`() {
        val repository = repository(usageCount = 2)

        render(repository)

        coVerify(exactly = 0) { repository.softDeleteExercise(5L) }
        compose.onAllNodes(hasText("Delete exercise?")).assertCountEquals(1)
        compose.onAllNodes(hasText("Used in 2 programs.", substring = true)).assertCountEquals(1)
        compose.onAllNodes(hasText("Existing workouts and history are preserved", substring = true))
            .assertCountEquals(1)
    }

    @Test
    fun `confirming delete soft-deletes and offers undo by name`() {
        val repository = repository(usageCount = 1)
        var backed = false

        render(repository) { backed = true }
        compose.onAllNodes(hasText("Delete"))[0].performClick()
        compose.waitForIdle()

        coVerify(exactly = 1) { repository.softDeleteExercise(5L) }
        compose.onAllNodes(hasText("Bench Press removed")).assertCountEquals(1)
        compose.onAllNodes(hasText("Undo")).assertCountEquals(1)
        assertFalse("editoren skal blive stående, så Undo kan nås", backed)
    }

    @Test
    fun `cancelling delete dialog leaves exercise intact`() {
        val repository = repository(usageCount = 0)

        render(repository)
        compose.onAllNodes(hasText("Cancel"))[0].performClick()
        compose.waitForIdle()

        coVerify(exactly = 0) { repository.softDeleteExercise(5L) }
        compose.onAllNodes(hasText("Delete exercise?")).assertCountEquals(0)
    }

    @Test
    fun `undo restores the exercise`() {
        val repository = repository()

        render(repository)
        compose.onAllNodes(hasText("Delete"))[0].performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasText("Undo"))[0].performClick()
        compose.waitForIdle()

        coVerify(exactly = 1) { repository.restoreExercise(5L) }
    }
}
