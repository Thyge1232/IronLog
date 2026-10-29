package com.example.mymenuapp.screenshots.coverage

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.mymenuapp.screenshots.FakeVolumeCockpitEditorHost
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.screens.analytics.AiExportScreen
import com.example.mymenuapp.ui.screens.analytics.AiExportUiState
import com.example.mymenuapp.ui.screens.analytics.AiExportViewModel
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.ProgressContent
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseUiState
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseViewModel
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.LibraryDeleteRequest
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryUiState
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryViewModel
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseListItem
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitScreen
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Fase 2b `g-data`: datatilstande i lyst og mørkt tema. */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class DataStatesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val today = LocalDate.of(2026, 10, 20)

    @Composable
    private fun Frame(dark: Boolean, content: @Composable () -> Unit) {
        IronLogTheme(darkTheme = dark) {
            Surface(color = MaterialTheme.colorScheme.background) { content() }
        }
    }

    private fun shot(path: String, fullScreen: Boolean) {
        if (fullScreen) captureScreenRoboImage(path) else compose.onRoot().captureRoboImage(path)
    }

    private fun capture(
        name: String,
        fullScreen: Boolean = false,
        interact: () -> Unit = {},
        content: @Composable (Boolean) -> Unit
    ) {
        val darkTheme = MutableStateFlow(false)
        compose.setContent {
            val dark by darkTheme.collectAsState()
            content(dark)
        }
        compose.waitForIdle()
        interact()
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        shot("src/test/screenshots/$name-light.png", fullScreen)
        darkTheme.value = true
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        shot("src/test/screenshots/$name-dark.png", fullScreen)
    }

    // ── Exercises ──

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
                ExerciseListItem.Single(meta(2, "Incline Dumbbell Press", MuscleGroup.CHEST, EquipmentType.DUMBBELL))
            ),
            MuscleGroup.BACK to listOf(
                ExerciseListItem.Single(meta(3, "Barbell Row", MuscleGroup.BACK, EquipmentType.BARBELL))
            )
        ),
        favoriteIds = setOf(1L),
        totalExerciseCountByMuscle = mapOf(MuscleGroup.CHEST to 2, MuscleGroup.BACK to 1)
    )

    private fun libraryViewModel(
        state: ExerciseLibraryUiState = libraryState,
        selectionMode: Boolean = false,
        selectedIds: Set<Long> = emptySet()
    ): ExerciseLibraryViewModel {
        val viewModel = mockk<ExerciseLibraryViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        every { viewModel.selectedIds } returns MutableStateFlow(selectedIds)
        every { viewModel.selectionMode } returns MutableStateFlow(selectionMode)
        every { viewModel.searchQuery } returns MutableStateFlow("")
        every { viewModel.activeBrandPickerGroup } returns MutableStateFlow<ExerciseListItem.VariantGroup?>(null)
        every { viewModel.deleteRequest } returns MutableStateFlow<LibraryDeleteRequest?>(null)
        every { viewModel.deletedExercise } returns MutableStateFlow<LibraryDeleteRequest?>(null)
        every { viewModel.errorMessage } returns MutableStateFlow<String?>(null)
        return viewModel
    }

    @Test
    fun `exercise library batch selection`() {
        val viewModel = libraryViewModel(selectionMode = true, selectedIds = setOf(1L, 2L))
        capture("exercise-library-batch-selection") { dark ->
            Frame(dark) {
                ExerciseLibraryScreen(
                    onBack = {},
                    onExerciseClick = {},
                    onBatchAdd = {},
                    onAddExerciseClick = {},
                    onEditExerciseClick = {},
                    viewModel = viewModel
                )
            }
        }
    }

    @Test
    fun `exercise library no match`() {
        val viewModel = libraryViewModel(
            state = libraryState.copy(groupedExercises = emptyMap(), filterMuscle = MuscleGroup.CHEST)
        )
        capture("exercise-library-no-match") { dark ->
            Frame(dark) {
                ExerciseLibraryScreen(
                    onBack = {},
                    onExerciseClick = {},
                    onBatchAdd = {},
                    onAddExerciseClick = {},
                    onEditExerciseClick = {},
                    viewModel = viewModel
                )
            }
        }
    }

    @Test
    fun `exercise library load failed`() {
        val viewModel = libraryViewModel(
            state = libraryState.copy(groupedExercises = emptyMap(), loadFailed = true)
        )
        capture("exercise-library-load-failed") { dark ->
            Frame(dark) {
                ExerciseLibraryScreen(
                    onBack = {},
                    onExerciseClick = {},
                    onBatchAdd = {},
                    onAddExerciseClick = {},
                    onEditExerciseClick = {},
                    viewModel = viewModel
                )
            }
        }
    }

    // ── Edit exercise ──

    private val editState = EditExerciseUiState(
        isLoading = false,
        name = "Incline Smith Press",
        primaryMuscle = MuscleGroup.CHEST,
        secondaryMuscles = setOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "Hammer Strength",
        originalPreferredIncrementKg = 2.5f,
        originalIsCustom = true
    )

    private fun editViewModel(state: EditExerciseUiState): EditExerciseViewModel {
        val viewModel = mockk<EditExerciseViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        return viewModel
    }

    @Test
    fun `edit exercise discard dialog`() {
        val viewModel = editViewModel(editState.copy(isDirty = true, showDiscardDialog = true))
        capture("edit-exercise-discard-dialog", fullScreen = true) { dark ->
            Frame(dark) {
                EditExerciseScreen(exerciseId = 42L, onBack = {}, onSaved = {}, viewModel = viewModel)
            }
        }
    }

    @Test
    fun `edit exercise delete dialog`() {
        val viewModel = editViewModel(editState.copy(showDeleteDialog = true))
        capture("edit-exercise-delete-dialog", fullScreen = true) { dark ->
            Frame(dark) {
                EditExerciseScreen(exerciseId = 42L, onBack = {}, onSaved = {}, viewModel = viewModel)
            }
        }
    }

    // ── Progress ──

    @Test
    fun `progress load failed`() {
        val state = AnalyticsUiState(
            selectedPeriod = ChartPeriod.LAST_12_WEEKS,
            today = today,
            loadFailed = true
        )
        capture("progress-screen-load-failed") { dark ->
            Frame(dark) {
                ProgressContent(
                    uiState = state,
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> }
                )
            }
        }
    }

    // ── Volume cockpit ──

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    private fun inputs() = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Day $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bench Press", listOf(MuscleGroup.CHEST), null, "9.0", 12, 0)
        ),
        restDaysPerRotation = -1,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 1,
        hiddenMuscles = emptySet()
    )

    private fun volumeViewModel(failTargets: Boolean): VolumeCockpitViewModel {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns if (failTargets) {
            flow { throw IllegalStateException("targets unavailable") }
        } else {
            flowOf(mapOf(MuscleGroup.CHEST to 10))
        }
        return VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
    }

    @Test
    fun `volume cockpit load error`() {
        val viewModel = volumeViewModel(failTargets = true)
        val host = FakeHost(MutableStateFlow(inputs()))
        capture("volume-cockpit-load-error") { dark ->
            Frame(dark) {
                VolumeCockpitScreen(onBack = {}, host = host, editorHost = FakeVolumeCockpitEditorHost(), vm = viewModel)
            }
        }
    }

    @Test
    fun `volume cockpit zero volume expanded`() {
        val viewModel = volumeViewModel(failTargets = false)
        val host = FakeHost(MutableStateFlow(inputs()))
        capture(
            "volume-cockpit-zero-volume-expanded",
            interact = { compose.onNodeWithContentDescription("Expand zero volume").performClick() }
        ) { dark ->
            Frame(dark) {
                // Klikkets ripple tonede ud med ustabil timing (rækken skiftede op til 8/255 mellem kørsler).
                @OptIn(ExperimentalMaterial3Api::class)
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    VolumeCockpitScreen(onBack = {}, host = host, editorHost = FakeVolumeCockpitEditorHost(), vm = viewModel)
                }
            }
        }
    }

    // ── Ai export ──

    @Test
    fun `ai export privacy gate`() {
        val viewModel = mockk<AiExportViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            AiExportUiState(today = today, showPrivacyDialog = true)
        )
        every { viewModel.events } returns emptyFlow()
        capture("ai-coach-studio-privacy-gate", fullScreen = true) { dark ->
            Frame(dark) {
                AiExportScreen(onBack = {}, viewModel = viewModel)
            }
        }
    }
}
