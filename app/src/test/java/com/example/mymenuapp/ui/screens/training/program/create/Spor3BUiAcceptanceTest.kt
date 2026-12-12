package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.StarterProgressionStyle
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.volume.ChainOperator
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.EffectiveWeeklyTarget
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.VolumeChain
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.screens.training.volume.LedgerRowView
import com.example.mymenuapp.ui.screens.training.volume.MuscleTargetEditorSheet
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitPane
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class Spor3BUiAcceptanceTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 12)
    private val slot = ExerciseSlotDraft(
        id = 101L,
        uiKey = 101L,
        exerciseId = 1L,
        exerciseName = "Squat",
        sets = "3",
        reps = "5",
        weight = "140",
        rpe = "8.0",
        progressionPreset = ProgressionPreset.NONE
    )
    private val day = WorkoutDayDraft(
        id = 1L,
        name = "Lower 1",
        exercises = persistentListOf(slot)
    )

    @Test
    fun `active edit program header exposes Open Today action`() {
        var navigated = 0
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = ProgramBuilderUiState(
                        programName = "Upper / Lower",
                        days = persistentListOf(day),
                        expandedDayId = 1L,
                        originalProgramId = 7L,
                        originalIsActive = true
                    ),
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = today,
                    actions = ProgramBuilderActions(onNavigateToLog = { navigated++ })
                )
            }
        }

        compose.onAllNodesWithText("Open Today", substring = true)[0].performClick()
        assertEquals(1, navigated)
        compose.onAllNodesWithTag(AddExerciseFooterTag).assertCountEquals(1)
    }

    @Test
    fun `compact edit context bar replaces header and hides tabs while editing expanded slot`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = ProgramBuilderUiState(
                        programName = "Upper / Lower",
                        days = persistentListOf(day),
                        expandedDayId = 1L,
                        expandedSlotUiKey = slot.uiKey,
                        activeInput = ActiveInputTarget(1L, slot.id, SlotField.WEIGHT)
                    ),
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = today,
                    actions = ProgramBuilderActions()
                )
            }
        }

        compose.onAllNodesWithTag(CompactEditContextBarTag).assertCountEquals(1)
        compose.onAllNodesWithText("Lower 1 · Editing Squat", substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("Add day").assertCountEquals(0)
        compose.onAllNodesWithText("Add exercise to Lower 1").assertCountEquals(0)
    }

    @Test
    fun `populated program list Create program sheet offers blank and starter templates`() {
        val state = TrainingProgramListUiState(
            programs = listOf(
                ProgramSummary(
                    program = ProgramTemplate(id = 1L, name = "Existing", isActive = true),
                    dayNames = "Push",
                    daysCount = 1,
                    exerciseCount = 3,
                    lastTrainedDate = today
                )
            ),
            isLoading = false
        )
        val vm = mockk<TrainingProgramListViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(state)
            every { effect } returns emptyFlow()
            every { today } returns this@Spor3BUiAcceptanceTest.today
        }

        compose.setContent {
            IronLogTheme {
                TrainingProgramListScreen(
                    onNavigateToProgramBuilder = {},
                    onCreateNewProgram = {},
                    viewModel = vm
                )
            }
        }

        compose.onAllNodesWithContentDescription("Create program")[0].performClick()
        compose.onAllNodesWithText("Blank custom program").assertCountEquals(1)
        compose.onAllNodesWithText("Upper / Lower (4d)")[0].performClick()
        compose.onAllNodesWithText("Block sync")[0].performClick()
        compose.onAllNodesWithText("Activate & go to Today")[0].performClick()

        verify {
            vm.onEvent(
                TrainingProgramListEvent.OnCreateFromStarterSplit(
                    splitId = StarterSplitId.UPPER_LOWER_4D,
                    progressionStyle = StarterProgressionStyle.BLOCK_SYNC,
                    activateAndGoToToday = true
                )
            )
        }
    }

    @Test
    fun `muscle target editor Reset to defaults exposes Undo in sheet snackbar`() {
        val modifiedChest = getDefaultTarget(MuscleGroup.CHEST) + 4
        compose.setContent {
            IronLogTheme {
                MuscleTargetEditorSheet(
                    currentBaselines = mapOf(MuscleGroup.CHEST to modifiedChest),
                    hiddenMuscles = emptySet(),
                    activeBlock = BlockType.ACCUMULATION,
                    volumeMultiplier = 1.0f,
                    onDismiss = {},
                    onSaveTargets = {},
                    onToggleVisibility = {}
                )
            }
        }

        compose.onAllNodesWithText("Reset to defaults")[0].performClick()
        compose.onAllNodesWithText("Undo").assertCountEquals(1)
        compose.onAllNodesWithText("Undo")[0].performClick()
        compose.onAllNodesWithText(modifiedChest.toString()).assertCountEquals(1)
    }

    @Test
    fun `ledger under-band row uses integer deficit`() {
        val underRow = LedgerRow(
            muscle = MuscleGroup.CHEST,
            baseline = 10,
            isDefaultBaseline = false,
            chain = VolumeChain(
                baseline = 10,
                factors = emptyList(),
                rawProduct = 10f,
                target = 10,
                operator = ChainOperator.EXACT,
                clampVerdict = EffectiveWeeklyTarget.ClampVerdict.NONE
            ),
            planned = 8,
            suppliers = emptyList(),
            status = VolumeRowStatus.UNDER,
            deltaPercent = -20
        )
        compose.setContent {
            IronLogTheme {
                LedgerRowView(
                    row = underRow,
                    actual = 8,
                    expanded = false,
                    onToggle = {},
                    onSupplier = null
                )
            }
        }
        compose.onAllNodesWithText("Under band · −2 sets").assertCountEquals(1)
    }

    @Test
    fun `volume cockpit pane renders Weekly muscle targets without internal save jargon`() {
        compose.setContent {
            IronLogTheme {
                VolumeCockpitPane(
                    state = VolumeCockpitViewModel.CockpitState(
                        week = CyclePlan.cycle[0],
                        currentIndex = 0,
                        rows = emptyList(),
                        inBandCount = 0,
                        restDaysPerRotation = 3,
                        restDaysInList = 0,
                        trainingDaysPerRotation = 4,
                        rotationDays = 7,
                        isAuto = true,
                        delta = null,
                        hasError = false,
                        actualByMuscle = null
                    ),
                    selectedWeek = 0,
                    expanded = null,
                    editorHost = null,
                    onSelectWeek = {},
                    onToggleMuscle = {},
                    onRetryLoad = {}
                )
            }
        }

        compose.onAllNodesWithText("Weekly muscle targets").assertCountEquals(1)
        compose.onAllNodesWithText("All programs · saved on Save all").assertCountEquals(0)
    }
}
