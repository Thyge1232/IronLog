package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseUiState
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseViewModel
import com.example.mymenuapp.ui.screens.training.exercises.library.editorChipCheckTag
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Populated custom exercise: name, equipment, brand/increment and muscles all render. */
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
        originalPreferredIncrementKg = 2.5f,
        originalIsCustom = true,
        isDirty = true
    )

    private fun render(
        dark: Boolean,
        exerciseId: Long = 42L,
        state: EditExerciseUiState = editState
    ): EditExerciseViewModel {
        val viewModel = mockk<EditExerciseViewModel>(relaxed = true)
        val uiState = MutableStateFlow(state)
        every { viewModel.uiState } returns uiState
        every { viewModel.setEquipment(any()) } answers {
            uiState.value = uiState.value.copy(equipment = firstArg<EquipmentType>())
        }
        every { viewModel.togglePrimary(any()) } answers {
            val m = firstArg<MuscleGroup>()
            val cur = uiState.value
            val primaries = listOfNotNull(cur.primaryMuscle) + cur.extraPrimaryMuscles
            val next = if (m in primaries) primaries - m else primaries + m
            uiState.value = cur.copy(
                primaryMuscle = next.firstOrNull(),
                extraPrimaryMuscles = next.drop(1)
            )
        }

        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    EditExerciseScreen(
                        exerciseId = exerciseId,
                        onBack = {},
                        onSaved = {},
                        viewModel = viewModel
                    )
                }
            }
        }
        return viewModel
    }

    private fun capture(name: String, dark: Boolean, exerciseId: Long = 42L, state: EditExerciseUiState = editState) {
        render(dark = dark, exerciseId = exerciseId, state = state)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    // Dialogen er egen window/root, så onRoot() rammer to rødder; skærmbilledet fanger begge.
    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureDialog(name: String, dark: Boolean, state: EditExerciseUiState) {
        render(dark = dark, state = state)
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `edit exercise light`() = capture("edit-exercise-light", dark = false)

    @Test
    fun `edit exercise dark`() = capture("edit-exercise-dark", dark = true)

    @Test
    fun `edit exercise shows the brand default and the override`() {
        render(dark = false)

        compose.onNodeWithText("Machine default 2.5 kg · Override 5 kg").assertExists()
    }

    @Test
    fun `machine exercise shows the brand row`() {
        render(dark = false)

        compose.onNodeWithText("Brand").assertExists()
        compose.onNodeWithText("Weight step").assertExists()
    }

    @Test
    fun `barbell exercise hides the brand row but keeps the weight step`() {
        render(
            dark = false,
            state = editState.copy(equipment = EquipmentType.BARBELL, brand = "Eleiko")
        )

        compose.onAllNodesWithText("Brand").assertCountEquals(0)
        compose.onAllNodesWithText("Eleiko").assertCountEquals(0)
        compose.onNodeWithText("Weight step").assertExists()
    }

    @Test
    fun `create exercise light`() = capture(
        "create-exercise-light",
        dark = false,
        exerciseId = -1L,
        state = EditExerciseUiState(isLoading = false)
    )

    @Test
    fun `create exercise dark`() = capture(
        "create-exercise-dark",
        dark = true,
        exerciseId = -1L,
        state = EditExerciseUiState(isLoading = false)
    )

    @Test
    fun `edit exercise delete lives in the overflow`() {
        val viewModel = render(dark = false, state = editState.copy(usageCount = 2))

        compose.onAllNodesWithText("Delete exercise").assertCountEquals(0)

        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("More options"))[0].performClick()
        compose.onAllNodesWithText("Delete exercise").assertCountEquals(1)
        compose.onAllNodes(hasText("Delete exercise"))[0].performClick()
        compose.waitForIdle()

        compose.onAllNodes(hasText("Delete exercise?")).assertCountEquals(1)
        compose.onAllNodes(hasText("Used in 2 programs.", substring = true)).assertCountEquals(1)
        compose.onAllNodes(hasText("Delete"))[0].performClick()

        verify { viewModel.deleteExercise() }
    }

    @Test
    fun `built in exercise can be deleted like any other (#94-2)`() {
        render(dark = false, state = editState.copy(originalIsCustom = false))

        compose.onAllNodesWithContentDescription("More options").assertCountEquals(1)
    }

    @Test
    fun `new exercise has no overflow menu`() {
        render(dark = false, exerciseId = -1L, state = EditExerciseUiState(isLoading = false))

        compose.onAllNodesWithContentDescription("More options").assertCountEquals(0)
    }

    @Test
    fun `create exercise requires name and primary muscle`() {
        render(dark = false, exerciseId = -1L, state = EditExerciseUiState(isLoading = false))

        compose.onNodeWithText("Name and primary muscle are required.").assertExists()
        compose.onNodeWithText("Save exercise").assertIsNotEnabled()
        compose.onAllNodesWithText("Name is required").assertCountEquals(0)
        compose.onAllNodesWithText("Select at least one primary muscle").assertCountEquals(0)
    }

    @Test
    fun `name only still needs a primary muscle`() {
        render(
            dark = false,
            exerciseId = -1L,
            state = EditExerciseUiState(isLoading = false, name = "Cable Fly")
        )

        compose.onNodeWithText("Name and primary muscle are required.").assertExists()
        compose.onNodeWithText("Save exercise").assertIsNotEnabled()
    }

    @Test
    fun `edit exercise hides the requirement when complete`() {
        render(dark = false)

        compose.onAllNodesWithText("Name and primary muscle are required.").assertCountEquals(0)
        compose.onNodeWithText("Save exercise").assertIsEnabled()
    }

    // R8:LOGIC-014
    @Test
    fun `an unchanged exercise disables save`() {
        render(dark = false, state = editState.copy(isDirty = false))

        compose.onNodeWithText("Save exercise").assertIsNotEnabled()
    }

    // R7:LOGIC-011
    @Test
    fun `a duplicate signature offers update existing and cancel`() {
        val viewModel = render(dark = false, state = editState.copy(pendingDuplicateId = 5L))

        compose.onNodeWithText("Update existing").assertExists()
        compose.onNodeWithText("Cancel").performClick()

        verify { viewModel.dismissDuplicate() }
    }

    // R9:UX-026 / UX-10
    @Test
    fun `the brand change dialog offers update, save as new and cancel`() {
        val viewModel = render(
            dark = false,
            state = editState.copy(showBrandChangeDialog = true, loggedSetCount = 14)
        )

        compose.onNodeWithText("14 logged sets", substring = true).assertExists()
        val updateBounds = compose.onNodeWithText("Update existing").getUnclippedBoundsInRoot()
        val saveAsNewBounds = compose.onNodeWithText("Save as new").getUnclippedBoundsInRoot()
        val cancelBounds = compose.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        assertTrue(
            "Update existing (${updateBounds.bottom}) skal stå over Save as new (${saveAsNewBounds.top})",
            updateBounds.bottom <= saveAsNewBounds.top
        )
        assertTrue(
            "Save as new (${saveAsNewBounds.bottom}) skal stå over Cancel (${cancelBounds.top})",
            saveAsNewBounds.bottom <= cancelBounds.top
        )

        compose.onNodeWithText("Save as new").performClick()
        verify { viewModel.saveExercise(asNew = true) }
    }

    @Test
    fun `the brand change dialog formats singular logged set`() {
        render(
            dark = false,
            state = editState.copy(showBrandChangeDialog = true, loggedSetCount = 1)
        )

        compose.onNodeWithText("1 logged set.", substring = true).assertExists()
    }

    @Test
    fun `cancel in the brand change dialog leaves the exercise unchanged`() {
        val viewModel = render(
            dark = false,
            state = editState.copy(showBrandChangeDialog = true, loggedSetCount = 14)
        )

        compose.onNodeWithText("Cancel").performClick()

        verify { viewModel.dismissBrandChange() }
        verify(exactly = 0) { viewModel.saveExercise(any(), any()) }
    }

    @Test
    fun `brand change dialog light`() = captureDialog(
        "edit-exercise-brand-change-dialog-light",
        dark = false,
        state = editState.copy(showBrandChangeDialog = true, loggedSetCount = 14)
    )

    @Test
    fun `brand change dialog dark`() = captureDialog(
        "edit-exercise-brand-change-dialog-dark",
        dark = true,
        state = editState.copy(showBrandChangeDialog = true, loggedSetCount = 14)
    )

    // #144.11: single-select Equipment chips dropper hoppende flueben; multi-select beholder flueben (#131).
    @Test
    fun `selecting a single-select equipment chip keeps it narrow without a check`() {
        render(dark = false)

        compose.onNodeWithTag(editorChipCheckTag("Dumbbell"), useUnmergedTree = true).assertDoesNotExist()
        val before = compose.onNodeWithText("Dumbbell").getUnclippedBoundsInRoot().width.value

        compose.onNodeWithText("Dumbbell").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Dumbbell").assertIsSelected()
        compose.onNodeWithTag(editorChipCheckTag("Dumbbell"), useUnmergedTree = true).assertDoesNotExist()
        val after = compose.onNodeWithText("Dumbbell").getUnclippedBoundsInRoot().width.value
        assertTrue("single-select chip grew unexpectedly ($before -> $after)", kotlin.math.abs(after - before) < 8f)
    }

    @Test
    fun `selecting a multi-select muscle chip widens it with the check`() {
        render(dark = false)

        compose.onNodeWithTag(editorChipCheckTag("Biceps"), useUnmergedTree = true).assertDoesNotExist()
        val before = compose.onNodeWithText("Biceps").getUnclippedBoundsInRoot().width.value

        compose.onNodeWithText("Biceps").performClick()
        compose.waitForIdle()

        val after = compose.onNodeWithText("Biceps").getUnclippedBoundsInRoot().width.value
        val check = compose
            .onNodeWithTag(editorChipCheckTag("Biceps"), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
            .width.value
        assertTrue("multi-select chip grew $before -> $after, less than the $check dp check", after - before >= check)
    }

    @Test
    fun `secondary muscles starts collapsed and keeps starting weight directly visible`() {
        render(dark = false)

        compose.onNodeWithText("Starting weight (optional)").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Secondary muscles"))
        compose.onNodeWithText("Shoulders, Triceps").assertExists()
        compose.onAllNodesWithText("Up to 2, optional.").assertCountEquals(0)

        compose.onNodeWithText("Secondary muscles").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Up to 2, optional.").assertExists()
    }

    @Test
    fun `the starting weight hint stays visible after typing`() {
        render(dark = false, state = editState.copy(startingWeightKg = "20"))

        compose.onNodeWithText("Enter sled or base weight for plate math.").assertExists()
        compose.onAllNodesWithText("0 kg").assertCountEquals(0)
    }

    // R7:LOGIC-012
    @Test
    fun `the brand picker offers Cybex`() {
        render(dark = false)

        compose.onAllNodes(hasText("Hammer Strength"))[0].performClick()

        compose.onAllNodes(hasScrollAction())[1].performScrollToNode(hasText("Cybex"))
        compose.onAllNodes(hasText("Cybex")).assertCountEquals(1)
    }

    @Test
    fun `barbell exercise shows bar weight chips 10 12 15 20 25`() {
        val viewModel = render(
            dark = false,
            state = editState.copy(equipment = EquipmentType.BARBELL, startingWeightKg = "20")
        )

        compose.onAllNodes(hasText("Bar weight (kg)")).assertCountEquals(1)
        listOf("10", "12", "15", "20", "25").forEach { chip ->
            compose.onAllNodes(hasText(chip) and !hasSetTextAction()).assertCountEquals(1)
        }
        compose.onAllNodes(hasText("20") and !hasSetTextAction())[0].assertIsSelected()
        compose.onAllNodes(hasText("15") and !hasSetTextAction())[0].performClick()

        verify { viewModel.setStartingWeight("15") }
    }

    @Test
    fun `user created brand Panatta is searchable in Choose brand and deduplicates presets`() {
        val viewModel = render(
            dark = false,
            state = editState.copy(availableBrands = listOf("Panatta", "HAMMER_STRENGTH"))
        )

        compose.onAllNodes(hasText("Hammer Strength"))[0].performClick()
        compose.waitForIdle()

        // HAMMER_STRENGTH normalizes to Hammer Strength and deduplicates against preset Hammer Strength.
        compose.onAllNodes(hasText("Hammer Strength")).assertCountEquals(2) // 1 in selector + 1 in sheet

        // Search for Panatta in the Choose brand sheet.
        compose.onAllNodes(hasSetTextAction()).onLast().performTextInput("pan")
        compose.waitForIdle()

        compose.onAllNodes(hasText("Panatta")).assertCountEquals(1)
        compose.onAllNodes(hasText("Cybex")).assertCountEquals(0)
    }

    @Test
    fun `Choose brand offers Use query for unseen brand`() {
        val viewModel = render(dark = false)

        compose.onAllNodes(hasText("Hammer Strength"))[0].performClick()
        compose.waitForIdle()

        compose.onAllNodes(hasSetTextAction()).onLast().performTextInput("Rogue")
        compose.waitForIdle()

        compose.onAllNodes(hasText("Use \"Rogue\"")).assertCountEquals(1)
        compose.onAllNodes(hasText("Use \"Rogue\""))[0].performClick()

        verify { viewModel.setBrand("Rogue") }
    }
}
