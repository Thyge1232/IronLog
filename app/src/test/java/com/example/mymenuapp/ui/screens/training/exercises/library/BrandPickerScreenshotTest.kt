package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ark ligger i eget vindue; derfor captureScreenRoboImage som i `IronLogSheetScreenshotTest`. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BrandPickerScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun variant(id: Long, brand: String?, increment: Float) = ExerciseWithMeta(
        exercise = Exercise(
            id = id,
            name = "Lat Pulldown",
            primaryMuscles = listOf(MuscleGroup.BACK),
            secondaryMuscles = listOf(MuscleGroup.BICEPS),
            equipment = EquipmentType.MACHINE,
            brand = brand,
            preferredIncrementKg = increment
        ),
        lastWeight = null,
        lastReps = null
    )

    private val group = ExerciseListItem.VariantGroup(
        groupKey = "lat pulldown_MACHINE",
        name = "Lat Pulldown",
        equipment = EquipmentType.MACHINE,
        variants = listOf(
            variant(4, null, 2.5f),
            variant(5, "Hammer Strength", 2.5f),
            variant(6, "Gym80", 1.25f)
        )
    )

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                BrandPickerBottomSheet(
                    group = group,
                    favoriteIds = setOf(5L),
                    isSelecting = true,
                    isSingleSelect = false,
                    selectedIds = setOf(5L),
                    onSelectVariant = {},
                    onToggleFavorite = {},
                    onEditVariant = {},
                    onDeleteVariant = {},
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `brand picker light`() = capture("brand-picker-light", dark = false)

    @Test
    fun `brand picker dark`() = capture("brand-picker-dark", dark = true)
}
