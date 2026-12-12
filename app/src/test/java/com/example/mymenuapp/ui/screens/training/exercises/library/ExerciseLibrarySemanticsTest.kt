package com.example.mymenuapp.ui.screens.training.exercises.library

import android.app.Application
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.nav.exerciseEditorHandler
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailState
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun `the library row shows no e1RM even when the exercise has a logged set`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                ),
                e1RmByExerciseId = mapOf(1L to 120.0)
            )
        )

        // #96: e1RM is no longer shown on library rows.
        compose.onAllNodes(hasText("e1RM", substring = true)).assertCountEquals(0)
        compose.onAllNodes(hasText("120", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `a row without an e1RM shows no badge`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onAllNodes(hasText("e1RM", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `a logged e1RM reaches the row neither rounded nor raw`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                ),
                e1RmByExerciseId = mapOf(1L to 119.6)
            )
        )

        compose.onAllNodes(hasText("120", substring = true)).assertCountEquals(0)
        compose.onAllNodes(hasText("119.6", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `a brand group shows no e1RM and a favorite label`() {
        val group = ExerciseListItem.VariantGroup(
            groupKey = "lat pulldown_MACHINE",
            name = "Lat Pulldown",
            equipment = EquipmentType.MACHINE,
            variants = listOf(
                meta(1L, "Lat Pulldown", equipment = EquipmentType.MACHINE, brand = "Gym80"),
                meta(2L, "Lat Pulldown", equipment = EquipmentType.MACHINE, brand = "Hammer")
            )
        )
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(MuscleGroup.CHEST to listOf(group)),
                favoriteIds = setOf(2L),
                e1RmByExerciseId = mapOf(1L to 80.0, 2L to 140.0)
            )
        )

        compose.onAllNodes(hasText("e1RM", substring = true)).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Favorite").assertCountEquals(1)
        compose.onNodeWithContentDescription("Choose brand for Lat Pulldown").assertExists()
        compose.onAllNodesWithContentDescription("Options").assertCountEquals(0)
    }

    @Test
    fun `the muscle and equipment filter chips are announced as dropdowns`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList)
        ).assertCountEquals(2)
        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList) and hasText("Muscle")
        ).assertExists()
        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList) and hasText("Equipment")
        ).assertExists()
    }

    @Test
    fun `a selection row exposes checkbox role and its selected state`() {
        compose.setContent {
            IronLogTheme {
                ExerciseLibraryRow(
                    meta = meta(1L, "Bench Press"),
                    selectionMode = true,
                    isSelected = true,
                    isFavorite = false,
                    onToggleFavorite = {},
                    onEdit = {},
                    onDelete = {},
                    onLongClick = null,
                    onClick = {}
                )
            }
        }

        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox) and
                SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        ).assertExists()
    }

    @Test
    fun `no matches names the active filters`() {
        assertEquals(
            "\"row\" · Back · Barbell · Favorites",
            activeFilterSummary("row", MuscleGroup.BACK, EquipmentType.BARBELL, true)
        )
        assertEquals(
            "\"row\" · Back · Barbell · Favorites · Recent",
            activeFilterSummary("row", MuscleGroup.BACK, EquipmentType.BARBELL, true, recentOnly = true)
        )
        assertEquals(null, activeFilterSummary("  ", null, null, false))
    }

    private fun renderLibrary(
        state: ExerciseLibraryUiState,
        isBatchAddMode: Boolean = false,
        savedExerciseName: String? = null,
        stateFlow: MutableStateFlow<ExerciseLibraryUiState>? = null,
        brandPickerGroup: ExerciseListItem.VariantGroup? = null,
        onEditExerciseClick: (Long) -> Unit = {},
        onBatchAdd: (List<Long>) -> Unit = {},
        selectionMode: Boolean = false,
        selectedIds: Set<Long> = emptySet(),
        deleted: LibraryDeleteRequest? = null,
        exerciseDetail: ExerciseDetailState? = null
    ): ExerciseLibraryViewModel {
        val viewModel = mockk<ExerciseLibraryViewModel>(relaxed = true)
        val uiStateFlow = stateFlow ?: MutableStateFlow(state)
        every { viewModel.uiState } returns uiStateFlow
        every { viewModel.selectedIds } returns MutableStateFlow(selectedIds)
        every { viewModel.selectionMode } returns MutableStateFlow(selectionMode)
        every { viewModel.searchQuery } returns MutableStateFlow("")
        every { viewModel.activeBrandPickerGroup } returns MutableStateFlow(brandPickerGroup)
        every { viewModel.deletedExercise } returns MutableStateFlow(deleted)
        every { viewModel.exerciseDetail } returns MutableStateFlow(exerciseDetail)
        every { viewModel.errorMessage } returns MutableStateFlow<String?>(null)

        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseLibraryScreen(
                        onBack = {},
                        onBatchAdd = onBatchAdd,
                        onAddExerciseClick = {},
                        onEditExerciseClick = onEditExerciseClick,
                        isBatchAddMode = isBatchAddMode,
                        savedExerciseName = savedExerciseName,
                        viewModel = viewModel
                    )
                }
            }
        }
        return viewModel
    }

    @Test
    fun `a partly selected brand group exposes its count as state description`() {
        val group = ExerciseListItem.VariantGroup(
            groupKey = "Chest Press|MACHINE",
            name = "Chest Press",
            equipment = EquipmentType.MACHINE,
            variants = listOf(
                meta(id = 5L, name = "Chest Press", equipment = EquipmentType.MACHINE, brand = "CYBEX"),
                meta(id = 6L, name = "Chest Press", equipment = EquipmentType.MACHINE, brand = "TECHNOGYM")
            )
        )
        val viewModel = mockk<ExerciseLibraryViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(MuscleGroup.CHEST to listOf(group))
            )
        )
        every { viewModel.selectedIds } returns MutableStateFlow(setOf(5L))
        every { viewModel.selectionMode } returns MutableStateFlow(true)
        every { viewModel.searchQuery } returns MutableStateFlow("")
        every { viewModel.activeBrandPickerGroup } returns MutableStateFlow<ExerciseListItem.VariantGroup?>(null)
        every { viewModel.deletedExercise } returns MutableStateFlow<LibraryDeleteRequest?>(null)
        every { viewModel.exerciseDetail } returns MutableStateFlow<ExerciseDetailState?>(null)
        every { viewModel.errorMessage } returns MutableStateFlow<String?>(null)

        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseLibraryScreen(
                        onBack = {},
                        onBatchAdd = {},
                        onAddExerciseClick = {},
                        onEditExerciseClick = {},
                        viewModel = viewModel
                    )
                }
            }
        }

        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 of 2 selected")
        ).assertExists()
    }

    @Test
    fun `returning from a save shows a saved snackbar`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            ),
            savedExerciseName = "Incline Smith Press"
        )
        compose.waitForIdle()

        compose.onNodeWithText("Incline Smith Press saved").assertExists()
    }

    @Test
    fun `resume keeps the pending create mark when a saved result came back`() {
        val viewModel = renderLibrary(ExerciseLibraryUiState(isLoading = false), savedExerciseName = "Leg Press")
        compose.waitForIdle()
        verify(exactly = 0) { viewModel.cancelPendingCreate() }
    }

    @Test
    fun `resume clears the pending create mark when no saved result came back`() {
        val viewModel = renderLibrary(ExerciseLibraryUiState(isLoading = false))
        compose.waitForIdle()
        verify(atLeast = 1) { viewModel.cancelPendingCreate() }
    }

    @Test
    fun `brand picker edit in the program builder picker routes to the exercise editor through nav`() {
        val routes = mutableListOf<Screen>()
        val group = ExerciseListItem.VariantGroup(
            groupKey = "Chest Press|MACHINE",
            name = "Chest Press",
            equipment = EquipmentType.MACHINE,
            variants = listOf(
                meta(id = 5L, name = "Chest Press", equipment = EquipmentType.MACHINE, brand = "CYBEX"),
                meta(id = 6L, name = "Chest Press", equipment = EquipmentType.MACHINE, brand = "TECHNOGYM")
            )
        )
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(MuscleGroup.CHEST to listOf(group))
            ),
            isBatchAddMode = true,
            brandPickerGroup = group,
            onEditExerciseClick = exerciseEditorHandler { routes += it }
        )
        compose.mainClock.advanceTimeBy(1_000)   // ModalBottomSheet-animationen

        compose.onNodeWithContentDescription("More options for Cybex").performClick()
        compose.onNodeWithText("Edit exercise").performClick()

        assertEquals(listOf<Screen>(Screen.EditExercise(exerciseId = 5L)), routes)
    }

    @Test
    fun `a new search scrolls the list back to the top`() {
        val items = (1..30).map { index ->
            ExerciseListItem.Single(meta(index.toLong(), "Exercise $index"))
        }
        val stateFlow = MutableStateFlow(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(MuscleGroup.CHEST to items)
            )
        )
        renderLibrary(stateFlow.value, stateFlow = stateFlow)

        compose.onNodeWithTag(ExerciseLibraryListTag).performScrollToIndex(20)
        compose.onNodeWithText("Exercise 1").assertDoesNotExist()

        stateFlow.value = stateFlow.value.copy(searchQuery = "exercise")
        compose.waitForIdle()

        compose.onNodeWithText("Exercise 1").assertIsDisplayed()
    }

    @Test
    fun `long press in browse mode does not start a selection`() {
        val viewModel = renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onNodeWithText("Bench Press").performTouchInput { longClick() }

        verify(exactly = 0) { viewModel.startSelectionWithItem(any()) }
        verify(exactly = 0) { viewModel.toggleExerciseSelection(any()) }
    }

    // R9:UX-022 — rækketryk åbner historikken; editoren ligger i ⋮.
    @Test
    fun `tapping a row opens the exercise history sheet instead of the editor`() {
        val viewModel = renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onNodeWithText("Bench Press").performClick()

        verify(exactly = 1) { viewModel.openExerciseDetail(1L) }
        verify(exactly = 0) { viewModel.deleteExercise(any()) }
    }

    @Test
    fun `the detail sheet edit action closes the sheet and opens the editor`() {
        val editedIds = mutableListOf<Long>()
        val viewModel = renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            ),
            exerciseDetail = ExerciseDetailState(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                isLoading = false
            ),
            onEditExerciseClick = { editedIds += it }
        )
        compose.mainClock.advanceTimeBy(1_000)   // ModalBottomSheet-animationen

        compose.onNodeWithText("Edit exercise").performClick()

        assertEquals(listOf(1L), editedIds)
        verify(exactly = 1) { viewModel.dismissExerciseDetail() }
    }

    // R9:LOGIC-019 — arket skriver støjbåndet som plateau, ikke som et tal.
    @Test
    fun `a move inside the noise band reads as flat in the detail sheet`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            ),
            exerciseDetail = ExerciseDetailState(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                isLoading = false,
                e1rmSeries = listOf(100f, 100.5f)
            )
        )
        compose.mainClock.advanceTimeBy(1_000)   // ModalBottomSheet-animationen

        compose.onNodeWithText("+1\u00A0kg").assertExists()
    }

    // R9:DS-012 — sletning melder navnet og tilbyder Undo.
    @Test
    fun `a deleted exercise is named in the undo snackbar`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            ),
            deleted = LibraryDeleteRequest(1L, "Bench Press")
        )
        compose.waitForIdle()

        compose.onNodeWithText("Bench Press removed").assertExists()
        compose.onNodeWithText("Undo").assertExists()
    }

    @Test
    fun `empty library has exactly one create exercise entry`() {
        renderLibrary(ExerciseLibraryUiState(isLoading = false))

        compose.onNodeWithText("No exercises yet").assertExists()
        compose.onAllNodes(hasText("Create exercise") or hasContentDescription("Create exercise"))
            .assertCountEquals(1)
    }

    @Test
    fun `populated library has exactly one create exercise entry`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onAllNodes(hasText("Create exercise") or hasContentDescription("Create exercise"))
            .assertCountEquals(1)
        val createBounds = compose.onNodeWithContentDescription("Create exercise").getUnclippedBoundsInRoot()
        assertTrue(
            "Create exercise touch target skal være mindst 48dp",
            createBounds.right - createBounds.left >= 48.dp && createBounds.bottom - createBounds.top >= 48.dp
        )
        compose.onNodeWithText("No exercises yet").assertDoesNotExist()
    }

    @Test
    fun `a filtered empty result offers no second create button`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = emptyMap(),
                filterMuscle = MuscleGroup.CHEST
            )
        )

        compose.onNodeWithText("No matching exercises").assertExists()
        compose.onAllNodes(hasText("Create custom exercise")).assertCountEquals(0)
        compose.onAllNodes(hasText("Create exercise") or hasContentDescription("Create exercise"))
            .assertCountEquals(1)
    }

    // R9:A11Y-013 — uvalgte rækker skal vise en tom cirkel, ikke intet.
    @Test
    fun `an unselected row still shows a selection indicator`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(
                        ExerciseListItem.Single(meta(1L, "Bench Press")),
                        ExerciseListItem.Single(meta(2L, "Chest Fly"))
                    )
                )
            ),
            selectionMode = true,
            selectedIds = setOf(1L)
        )

        compose.onAllNodesWithTag(SelectionIndicatorTag, useUnmergedTree = true)
            .assertCountEquals(2)
    }

    @Test
    fun `equipment filter dropdown offers all seven equipment types`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onNodeWithText("Equipment").performClick()

        listOf("Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight", "Kettlebell", "Band")
            .forEach { label -> compose.onNodeWithText(label).assertIsDisplayed() }
    }

    @Test
    fun `batch selection places Add N exercises in sticky bottom bar`() {
        var added: List<Long>? = null
        renderLibrary(
            state = ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(
                        ExerciseListItem.Single(meta(1L, "Bench Press")),
                        ExerciseListItem.Single(meta(2L, "Chest Fly"))
                    )
                )
            ),
            selectionMode = true,
            selectedIds = setOf(1L, 2L),
            onBatchAdd = { added = it }
        )

        compose.onAllNodesWithText("Add (2)").assertCountEquals(0)
        compose.onNodeWithText("Add 2 exercises").assertIsEnabled().performClick()

        assertEquals(listOf(1L, 2L), added)
    }

    @Test
    fun `batch selection disables bottom button when zero selected`() {
        renderLibrary(
            state = ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            ),
            selectionMode = true,
            selectedIds = emptySet()
        )

        compose.onNodeWithText("Select exercises").assertIsNotEnabled()
    }

    @Test
    fun `favorited and non-favorited titles keep identical left margin`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(
                        ExerciseListItem.Single(meta(1L, "Bench Press")),
                        ExerciseListItem.Single(meta(2L, "Chest Fly"))
                    )
                ),
                favoriteIds = setOf(1L)
            )
        )

        val favBounds = compose.onNodeWithText("Bench Press", substring = true).getUnclippedBoundsInRoot()
        val normalBounds = compose.onNodeWithText("Chest Fly").getUnclippedBoundsInRoot()
        assertEquals(favBounds.left, normalBounds.left)
    }

    @Test
    fun `edit exercise screen target muscle chips sit in a primary and an expandable secondary row`() {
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

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Secondary muscles"))
        compose.onNodeWithText("Shoulders, Triceps").assertIsDisplayed()
        compose.onAllNodes(hasText("Chest")).assertCountEquals(1)

        compose.onNodeWithText("Secondary muscles").performClick()
        compose.waitForIdle()

        // S14: to rækker (Primary, Secondary) med hvert sit sæt chips; Primary står før Secondary i træet.
        compose.onAllNodes(hasText("Chest"))[0].assertIsSelected()
        compose.onAllNodes(hasText("Chest"))[1].assertIsNotSelected()
        compose.onAllNodes(hasText("Shoulders"))[0].assertIsNotSelected()
        compose.onAllNodes(hasText("Shoulders"))[1].assertIsSelected()
        compose.onAllNodes(hasText("Triceps"))[0].assertIsNotSelected()
        compose.onAllNodes(hasText("Triceps"))[1].assertIsSelected()
        compose.onAllNodes(hasText("Biceps") and isNotSelected()).assertCountEquals(2)
    }

    @Test
    fun `MACHINE exercise with 1 variant shows Add brand variant and opens brand picker`() {
        val singleMachine = meta(10L, "Chest Press", muscle = MuscleGroup.CHEST, equipment = EquipmentType.MACHINE, brand = "Matrix")
        val viewModel = renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(singleMachine))
                )
            )
        )

        compose.onAllNodes(hasContentDescription("More options for Chest Press"))[0].performClick()
        compose.onAllNodes(hasText("Add brand variant")).assertCountEquals(1)
        compose.onAllNodes(hasText("Add brand variant"))[0].performClick()

        verify(exactly = 1) { viewModel.openBrandPickerForSingle(singleMachine) }
    }

    @Test
    fun `CABLE exercise with 1 variant shows Add brand variant`() {
        val singleCable = meta(11L, "Cable Fly", muscle = MuscleGroup.CHEST, equipment = EquipmentType.CABLE, brand = "Life Fitness")
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(singleCable))
                )
            )
        )

        compose.onAllNodes(hasContentDescription("More options for Cable Fly"))[0].performClick()
        compose.onAllNodes(hasText("Add brand variant")).assertCountEquals(1)
    }

    @Test
    fun `BARBELL exercise with 1 variant does not show Add brand variant`() {
        val singleBarbell = meta(12L, "Bench Press", muscle = MuscleGroup.CHEST, equipment = EquipmentType.BARBELL)
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(singleBarbell))
                )
            )
        )

        compose.onAllNodes(hasContentDescription("More options for Bench Press"))[0].performClick()
        compose.onAllNodes(hasText("Add brand variant")).assertCountEquals(0)
    }

    @Test
    fun `selectionMode BackHandler with selected items shows Discard N selected dialog`() {
        val viewModel = mockk<ExerciseLibraryViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )
        every { viewModel.selectedIds } returns MutableStateFlow(setOf(1L, 2L))
        every { viewModel.selectionMode } returns MutableStateFlow(true)
        every { viewModel.searchQuery } returns MutableStateFlow("")
        every { viewModel.activeBrandPickerGroup } returns MutableStateFlow(null)
        every { viewModel.deletedExercise } returns MutableStateFlow(null)
        every { viewModel.exerciseDetail } returns MutableStateFlow(null)
        every { viewModel.errorMessage } returns MutableStateFlow(null)

        lateinit var backDispatcher: OnBackPressedDispatcher
        compose.setContent {
            IronLogTheme {
                backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseLibraryScreen(
                        onBack = {},
                        onBatchAdd = {},
                        onAddExerciseClick = {},
                        onEditExerciseClick = {},
                        viewModel = viewModel
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.runOnIdle { backDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onAllNodes(hasText("Discard 2 selected?")).assertCountEquals(1)
        verify(exactly = 0) { viewModel.toggleSelectionMode(false) }

        compose.onAllNodes(hasText("Discard"))[0].performClick()
        compose.waitForIdle()

        verify(exactly = 1) { viewModel.toggleSelectionMode(false) }
    }

    @Test
    fun `selectionMode BackHandler with zero selected exits selectionMode without dialog`() {
        val viewModel = mockk<ExerciseLibraryViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )
        every { viewModel.selectedIds } returns MutableStateFlow(emptySet())
        every { viewModel.selectionMode } returns MutableStateFlow(true)
        every { viewModel.searchQuery } returns MutableStateFlow("")
        every { viewModel.activeBrandPickerGroup } returns MutableStateFlow(null)
        every { viewModel.deletedExercise } returns MutableStateFlow(null)
        every { viewModel.exerciseDetail } returns MutableStateFlow(null)
        every { viewModel.errorMessage } returns MutableStateFlow(null)

        lateinit var backDispatcher: OnBackPressedDispatcher
        compose.setContent {
            IronLogTheme {
                backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseLibraryScreen(
                        onBack = {},
                        onBatchAdd = {},
                        onAddExerciseClick = {},
                        onEditExerciseClick = {},
                        viewModel = viewModel
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.runOnIdle { backDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onAllNodes(hasText("Discard", substring = true)).assertCountEquals(0)
        verify(exactly = 1) { viewModel.toggleSelectionMode(false) }
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", application = Application::class)
    @Test
    fun `360dp filter bar displays Muscle Equipment Favorites and Recent without clipping Favorites`() {
        renderLibrary(
            ExerciseLibraryUiState(
                isLoading = false,
                groupedExercises = linkedMapOf(
                    MuscleGroup.CHEST to listOf(ExerciseListItem.Single(meta(1L, "Bench Press")))
                )
            )
        )

        compose.onAllNodes(hasText("Muscle")).assertCountEquals(1)
        compose.onAllNodes(hasText("Equipment")).assertCountEquals(1)
        compose.onAllNodes(hasText("Favorites")).assertCountEquals(1)
        compose.onAllNodes(hasText("Recent")).assertCountEquals(1)

        val favBounds = compose.onAllNodes(hasText("Favorites"))[0].getUnclippedBoundsInRoot()
        assertTrue(
            "Favorites chip clipped at right edge (${favBounds.right}) on 360dp",
            favBounds.right <= 360.dp
        )
    }
}
