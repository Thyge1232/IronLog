package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The cleared-brand notice is a one-shot: a recreate must not show it a second time. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class EditExerciseNoticeTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = mockk<ExerciseRepository>().apply {
        every { observeDistinctBrands() } returns flowOf(emptyList())
        coEvery { getExerciseUsageCount(any()) } returns 0
    }
    private val exerciseDao = mockk<ExerciseDao>(relaxed = true)
    private val viewModel = EditExerciseViewModel(repository, SavedStateHandle(), exerciseDao)

    private fun showScreen(): StateRestorationTester {
        coEvery { repository.getExerciseById(EXERCISE_ID) } returns Exercise(
            id = EXERCISE_ID,
            name = "Lat Pulldown",
            primaryMuscles = listOf(MuscleGroup.BACK),
            equipment = EquipmentType.MACHINE,
            brand = "Matrix"
        )
        val tester = StateRestorationTester(compose)
        tester.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    EditExerciseScreen(
                        exerciseId = EXERCISE_ID,
                        onBack = {},
                        onSaved = {},
                        viewModel = viewModel
                    )
                }
            }
        }
        compose.waitUntil { viewModel.uiState.value.equipment == EquipmentType.MACHINE }
        return tester
    }

    @Test
    fun `the cleared-brand notice is not repeated after a recreate`() {
        val tester = showScreen()

        compose.runOnIdle { viewModel.setEquipment(EquipmentType.BARBELL) }
        compose.waitUntil {
            compose.onAllNodesWithText(NOTICE).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText(NOTICE).assertCountEquals(1)

        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        compose.onAllNodesWithText(NOTICE).assertCountEquals(0)
        assertNull(viewModel.uiState.value.noticeMessage)
    }

    private companion object {
        const val EXERCISE_ID = 7L
        const val NOTICE = "Brand cleared: it only applies to Machine or Cable."
    }
}
