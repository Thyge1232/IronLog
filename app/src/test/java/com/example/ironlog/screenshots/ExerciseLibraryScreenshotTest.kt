package com.example.ironlog.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.local.ExerciseDao.ExerciseWithMeta
import com.example.ironlog.data.models.EquipmentType
import com.example.ironlog.data.models.Exercise
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.ui.screens.analytics.ExerciseDetailSet
import com.example.ironlog.ui.screens.analytics.ExerciseDetailState
import com.example.ironlog.ui.screens.analytics.ExerciseNextTarget
import com.example.ironlog.ui.screens.training.exercises.library.ExerciseLibraryChipRowTag
import com.example.ironlog.ui.screens.training.exercises.library.ExerciseLibraryScreen
import com.example.ironlog.ui.screens.training.exercises.library.ExerciseLibraryUiState
import com.example.ironlog.ui.screens.training.exercises.library.ExerciseLibraryViewModel
import com.example.ironlog.ui.screens.training.exercises.library.ExerciseListItem
import com.example.ironlog.ui.screens.training.exercises.library.LibraryDeleteRequest
import com.example.ironlog.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Fixed state: a screenshot photographs one frame; `ExerciseLibraryViewModelTest` covers the pipeline.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ExerciseLibraryScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun meta(
        id: Long,
        name: String,
        muscle: MuscleGroup,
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

    private val libraryState = ExerciseLibraryUiState(
        isLoading = false,
        groupedExercises = linkedMapOf(
            MuscleGroup.CHEST to listOf(
                ExerciseListItem.Single(meta(1, "Bench Press", MuscleGroup.CHEST, EquipmentType.BARBELL, "Eleiko")),
                ExerciseListItem.Single(meta(2, "Incline Dumbbell Press", MuscleGroup.CHEST, EquipmentType.DUMBBELL)),
                ExerciseListItem.Single(meta(3, "Chest Fly", MuscleGroup.CHEST, EquipmentType.MACHINE, "Technogym"))
            ),
            MuscleGroup.BACK to listOf(
                ExerciseListItem.VariantGroup(
                    groupKey = "lat pulldown_MACHINE",
                    name = "Lat Pulldown",
                    equipment = EquipmentType.MACHINE,
                    variants = listOf(
                        meta(4, "Lat Pulldown", MuscleGroup.BACK, EquipmentType.MACHINE, "Hammer Strength"),
                        meta(5, "Lat Pulldown", MuscleGroup.BACK, EquipmentType.MACHINE, "Gym80")
                    )
                ),
                ExerciseListItem.Single(meta(6, "Barbell Row", MuscleGroup.BACK, EquipmentType.BARBELL))
            ),
            MuscleGroup.QUADS to listOf(
                ExerciseListItem.Single(meta(7, "Squat", MuscleGroup.QUADS, EquipmentType.BARBELL))
            ),
            MuscleGroup.CORE to listOf(
                ExerciseListItem.Single(meta(8, "Plank", MuscleGroup.CORE, EquipmentType.BODYWEIGHT))
            )
        ),
        favoriteIds = setOf(1L, 7L),
        // Rows do not show e1RM even when two exercises have one; the 8 dp gap and title ellipsis show in the goldens.
        e1RmByExerciseId = mapOf(1L to 120.0, 6L to 115.2),
        totalExerciseCountByMuscle = mapOf(
            MuscleGroup.CHEST to 3,
            MuscleGroup.BACK to 3,
            MuscleGroup.QUADS to 1,
            MuscleGroup.CORE to 1
        )
    )

    // A 28-character name with brand and favourite must wrap, not clip, at fontScale 1.3.
    private val longNameState = libraryState.copy(
        groupedExercises = linkedMapOf(
            MuscleGroup.CHEST to listOf(
                ExerciseListItem.Single(
                    meta(9, "Incline Dumbbell Bench Press", MuscleGroup.CHEST, EquipmentType.DUMBBELL, "Eleiko")
                )
            ) + libraryState.groupedExercises.getValue(MuscleGroup.CHEST)
        ),
        favoriteIds = libraryState.favoriteIds + 9L,
        e1RmByExerciseId = libraryState.e1RmByExerciseId + (9L to 102.5),
        totalExerciseCountByMuscle = libraryState.totalExerciseCountByMuscle + (MuscleGroup.CHEST to 4)
    )

    // Tapping the row opens the detail sheet instead of the editor.
    private val detailState = ExerciseDetailState(
        exerciseId = 1L,
        exerciseName = "Bench Press",
        isLoading = false,
        lastDate = LocalDate.of(2026, 10, 27),
        lastSets = listOf(ExerciseDetailSet(100.0, 3, 9f), ExerciseDetailSet(90.0, 5, 8.5f)),
        e1rmSeries = listOf(105f, 109f, 114.3f),
        nextTarget = ExerciseNextTarget(90.0, 5, 8f)
    )

    private fun render(
        dark: Boolean,
        state: ExerciseLibraryUiState = libraryState,
        detail: ExerciseDetailState? = null
    ) {
        val viewModel = mockk<ExerciseLibraryViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        every { viewModel.selectedIds } returns MutableStateFlow<Set<Long>>(emptySet())
        every { viewModel.selectionMode } returns MutableStateFlow(false)
        every { viewModel.searchQuery } returns MutableStateFlow("")
        every { viewModel.activeBrandPickerGroup } returns MutableStateFlow<ExerciseListItem.VariantGroup?>(null)
        every { viewModel.deletedExercise } returns MutableStateFlow<LibraryDeleteRequest?>(null)
        every { viewModel.exerciseDetail } returns MutableStateFlow(detail)
        every { viewModel.errorMessage } returns MutableStateFlow<String?>(null)

        compose.setContent {
            IronLogTheme(darkTheme = dark) {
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
    }

    private fun capture(
        name: String,
        dark: Boolean,
        state: ExerciseLibraryUiState = libraryState
    ) {
        render(dark = dark, state = state)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    // Scrolled to chip 4: the left edge shows the start gradient over the chip's beginning, and the right edge clips a chip mid-word; without scrollAwareFadeEdges both cuts would be hard.
    private fun captureChipRow(name: String, dark: Boolean) {
        render(dark = dark)
        compose.onNodeWithTag(ExerciseLibraryChipRowTag).performScrollToIndex(3)
        compose.onNodeWithTag(ExerciseLibraryChipRowTag)
            .captureRoboImage("src/test/screenshots/$name.png")
    }

    // Row tap opens history; the sheet lives in its own window, like the brand sheet.
    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureDetailSheet(name: String, dark: Boolean) {
        render(dark = dark, detail = detailState)
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `exercise library light`() = capture("exercise-library-light", dark = false)

    @Test
    fun `exercise library dark`() = capture("exercise-library-dark", dark = true)

    @Test
    fun `exercise library chip row fades both edges light`() = captureChipRow(
        name = "exercise-library-chip-fade-light",
        dark = false
    )

    @Test
    fun `exercise library chip row fades both edges dark`() = captureChipRow(
        name = "exercise-library-chip-fade-dark",
        dark = true
    )

    @Test
    fun `exercise library detail sheet light`() =
        captureDetailSheet("exercise-library-detail-light", dark = false)

    @Test
    fun `exercise library detail sheet dark`() =
        captureDetailSheet("exercise-library-detail-dark", dark = true)

    @Test
    fun `exercise library empty light`() = capture(
        "exercise-library-empty-light",
        dark = false,
        state = ExerciseLibraryUiState(isLoading = false)
    )

    @Test
    fun `exercise library empty dark`() = capture(
        "exercise-library-empty-dark",
        dark = true,
        state = ExerciseLibraryUiState(isLoading = false)
    )

    @Test
    fun `exercise library first run hides search and filter chips`() {
        render(dark = false, state = ExerciseLibraryUiState(isLoading = false))

        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onAllNodesWithTag(ExerciseLibraryChipRowTag).assertCountEquals(0)
        compose.onAllNodesWithText("Create exercise").assertCountEquals(1)
    }

    @Test
    fun `exercise library populated keeps search and filter chips`() {
        render(dark = false)

        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
        compose.onAllNodesWithTag(ExerciseLibraryChipRowTag).assertCountEquals(1)
    }

    // The Settings entry is the same gear button on every tab.
    @Test
    fun `exercise library root tab exposes the shared Settings action`() {
        render(dark = false)

        compose.onNodeWithContentDescription("Settings").assertIsDisplayed()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `exercise library large font shows the whole long name`() {
        render(dark = false, state = longNameState)

        compose.onNodeWithText("Incline Dumbbell Bench Press", substring = true).assertIsDisplayed()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `exercise library large font light`() =
        capture("exercise-library-large-font-light", dark = false, state = longNameState)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `exercise library large font dark`() =
        capture("exercise-library-large-font-dark", dark = true, state = longNameState)
}
