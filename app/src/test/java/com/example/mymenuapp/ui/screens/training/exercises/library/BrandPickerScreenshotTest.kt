package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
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

    private fun render(
        isSelecting: Boolean,
        onSelectVariant: (Long) -> Unit = {},
        onAddBrand: (String) -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                BrandPickerBottomSheet(
                    group = group,
                    favoriteIds = setOf(5L),
                    isSelecting = isSelecting,
                    isSingleSelect = false,
                    selectedIds = setOf(5L),
                    onSelectVariant = onSelectVariant,
                    onToggleFavorite = {},
                    onEditVariant = {},
                    onDeleteVariant = {},
                    onDismiss = {},
                    onAddBrand = onAddBrand
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `the sheet splits favorites from all brands`() {
        render(isSelecting = true)

        compose.onNodeWithText("FAVORITES").assertExists()
        compose.onNodeWithText("ALL BRANDS").assertExists()
    }

    @Test
    fun `the weight step is part of the clickable row`() {
        var selectedId: Long? = null
        render(isSelecting = true, onSelectVariant = { selectedId = it })

        compose.onNodeWithText("Weight step 1.25\u00A0kg").performClick()

        assertEquals(6L, selectedId)
    }

    @Test
    fun `selecting mode tells the lifter that a tap picks the brand`() {
        render(isSelecting = true)

        compose.onNodeWithText("Machine · tap one or more brands").assertExists()
    }

    @Test
    fun `browse mode tells the lifter that a tap opens the history`() {
        render(isSelecting = false)

        compose.onNodeWithText("Machine · tap a brand to see its history").assertExists()
    }

    @Test
    fun `the title is the exercise name and the missing brand reads No brand`() {
        render(isSelecting = false)

        compose.onNodeWithText("Lat Pulldown").assertExists()
        compose.onNodeWithText("No brand").assertExists()
    }

    @Test
    fun `Done only exists while picking`() {
        render(isSelecting = false)
        compose.onAllNodesWithText("Done").assertCountEquals(0)
    }

    @Test
    fun `Done exists while picking`() {
        render(isSelecting = true)
        compose.onNodeWithText("Done").assertExists()
    }

    @Test
    fun `picking mode exposes selected and unselected row states`() {
        render(isSelecting = true)

        compose.onAllNodes(hasText("Hammer Strength", substring = true))[0].assertIsSelected()
        compose.onAllNodes(hasText("Gym80", substring = true))[0].assertIsNotSelected()
    }

    @Test
    fun `add brand flow submits the new brand name`() {
        var addedBrand: String? = null
        render(isSelecting = false, onAddBrand = { addedBrand = it })

        compose.onNodeWithText("Add brand").performClick()
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Cybex")
        compose.onNodeWithText("Save brand").performClick()

        assertEquals("Cybex", addedBrand)
    }

    @Test
    fun `brand picker light`() = capture("brand-picker-light", dark = false)

    @Test
    fun `brand picker dark`() = capture("brand-picker-dark", dark = true)

    @Test
    fun `BrandNamePickerSheet lists DB brand Panatta and supports search plus Use custom`() {
        var picked: String? = null
        compose.setContent {
            IronLogTheme {
                BrandNamePickerSheet(
                    selectedBrand = "",
                    dbBrands = listOf("Panatta", "HAMMER_STRENGTH"),
                    onPick = { picked = it },
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onAllNodes(hasText("Hammer Strength")).assertCountEquals(1)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Panatta"))
        compose.onAllNodes(hasText("Panatta")).assertCountEquals(1)

        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Rogue")
        compose.waitForIdle()

        compose.onAllNodes(hasText("Use \"Rogue\"")).assertCountEquals(1)
        compose.onAllNodes(hasText("Use \"Rogue\""))[0].performClick()
        assertEquals("Rogue", picked)
    }
}
