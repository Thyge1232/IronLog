package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.screens.training.log.QuickExercisePickerSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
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
class QuickExercisePickerScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun exercise(
        id: Long,
        name: String,
        equipment: EquipmentType?,
        lastWeight: Double? = null,
        lastReps: Int? = null,
        brand: String? = null
    ) = ExerciseDao.ExerciseWithMeta(
        exercise = Exercise(
            id = id,
            name = name,
            primaryMuscles = listOf(MuscleGroup.CHEST),
            equipment = equipment,
            brand = brand
        ),
        lastWeight = lastWeight,
        lastReps = lastReps
    )

    private fun show(dark: Boolean) {
        val exercises = persistentMapOf(
            MuscleGroup.CHEST to persistentListOf(
                exercise(1, "Bench Press", EquipmentType.BARBELL, 97.5, 6),
                exercise(2, "Incline DB Press", EquipmentType.DUMBBELL, 34.0, 10),
                exercise(3, "Cable Fly", EquipmentType.CABLE, 20.0, 12),
                exercise(4, "Chest Press", EquipmentType.MACHINE, 60.0, 10, brand = "Hammer Strength"),
                exercise(5, "Dips", EquipmentType.BODYWEIGHT)
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                QuickExercisePickerSheet(
                    exercises = exercises,
                    selectedIds = persistentSetOf(1L, 2L),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 10, 23)
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `picker light`() {
        show(dark = false)
        captureScreenRoboImage("src/test/screenshots/picker-light.png")
    }

    @Test
    fun `picker dark`() {
        show(dark = true)
        captureScreenRoboImage("src/test/screenshots/picker-dark.png")
    }
}
