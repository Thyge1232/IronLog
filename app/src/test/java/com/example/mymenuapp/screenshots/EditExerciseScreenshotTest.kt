package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseUiState
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The edit screen had no golden. The state is a populated custom exercise so every section that
 * can render does: name, muscles (primary + secondaries), equipment, and the advanced brand/
 * increment block, which the screen auto-expands when a brand or non-default increment is set.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class EditExerciseScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val editState = EditExerciseUiState(
        isLoading = false,
        name = "Incline Smith Press",
        primaryMuscle = MuscleGroup.CHEST,
        secondaryMuscles = setOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "Hammer Strength",
        preferredIncrementKg = 5.0f,
        originalIsCustom = true
    )

    private fun render(dark: Boolean) {
        val viewModel = mockk<EditExerciseViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(editState)

        compose.setContent {
            IronLogTheme(darkTheme = dark) {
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
    }

    private fun capture(name: String, dark: Boolean) {
        render(dark = dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `edit exercise light`() = capture("edit-exercise-light", dark = false)

    @Test
    fun `edit exercise dark`() = capture("edit-exercise-dark", dark = true)
}
