package com.example.mymenuapp.screenshots.coverage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.Lucide
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.nav.FinishWorkoutBar
import com.example.mymenuapp.nav.RestTimerBar
import com.example.mymenuapp.nav.WorkoutLogTopBar
import com.example.mymenuapp.ui.screens.backup.BackupScreen
import com.example.mymenuapp.ui.screens.backup.BackupViewModel
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.CopyHistoryBottomSheet
import com.example.mymenuapp.ui.screens.training.log.ExerciseGridCard
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.log.PAGER_CENTER
import com.example.mymenuapp.ui.screens.training.log.PAGER_PAGE_COUNT
import com.example.mymenuapp.ui.screens.training.log.PostSessionFlashScreen
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarContent
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionScreen
import com.example.mymenuapp.ui.screens.training.program.create.advanceLabel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

// Golden-dækning for g-log: hver tilstand i fundregisterets række, lys og mørk. Fixtures er
// genbrugt fra WorkoutSession-, WorkoutCalendar-, PostSessionFlash- og Backup-testene.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class LogStatesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 28)

    private fun set(id: Long, number: Int, completed: Boolean) = SetInput(
        id = id,
        plannedExerciseId = 101L,
        setNumber = number,
        reps = 8,
        rpe = if (completed) 8f else null,
        weight = 100.0,
        isCompleted = completed,
        volume = if (completed) 800.0 else 0.0,
        estimated1RM = if (completed) 127.0 else 0.0
    )

    private val card = ExerciseWithSets(
        clientId = "ex_bench_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 1L,
            workoutId = 10L,
            order = 0,
            targetSets = 2,
            targetReps = 8,
            targetWeight = 100.0,
            targetRpe = 8f
        ),
        template = Exercise(id = 1L, name = "Bench Press", equipment = EquipmentType.BARBELL),
        sets = persistentListOf(set(1001L, 1, true), set(1002L, 2, false)),
        targetDisplay = "→ 100 kg × 8 @ 8",
        progressionPreset = ProgressionPreset.STRAIGHT_SETS
    )

    private val completedCard = card.copy(
        exercise = card.exercise.copy(
            nextSessionTargetWeight = 102.5,
            nextSessionTargetReps = 8,
            nextSessionTargetRpe = 8f
        ),
        sets = persistentListOf(set(1001L, 1, true), set(1002L, 2, true))
    )

    private val pastPage = WorkoutPageState(
        date = today.minusDays(1),
        isLoading = false,
        hasWorkout = true,
        workout = PlannedWorkout(
            id = 10L,
            scheduledDate = today.minusDays(1),
            programId = 1L,
            dayId = 1L,
            dayType = "Push A",
            isCompleted = false
        ),
        exercises = persistentListOf(card)
    )

    private val summary = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 83,
        prsBroken = 0,
        topLiftName = "Bench Press",
        topLiftDelta = 3.9,
        totalCompletedSets = 18,
        hasRpeData = true,
        previousSessionTonnage = 7_294.0,
        previousSessionDurationMinutes = 54,
        durationDeltaMinutes = 3,
        avgSignedRpeDeviation = 0.1f,
        liftDeltas = emptyList(),
        volumeDeltaKg = -51.0,
        blockPRsBroken = 0,
        topBlockLiftName = null,
        topBlockLiftDelta = null,
        blockLiftDeltas = emptyList()
    )

    private val periodization = ProgramPeriodization(
        programId = 1L,
        programName = "Upper/Lower Bench",
        blockType = BlockType.INTENSIFICATION,
        weekInBlock = 3,
        currentWeek = 3,
        progressionScheme = "DOUBLE_PROGRESSION"
    )

    private fun capture(
        name: String,
        dark: Boolean,
        window: Boolean = false,
        settle: Boolean = true,
        before: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        if (settle) {
            compose.waitForIdle()
        }
        before()
        if (settle) {
            compose.waitForIdle()
        }
        if (window) {
            captureScreenRoboImage("src/test/screenshots/$name.png")
        } else {
            compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
        }
    }

    @Test
    fun `today without workout light`() =
        capture("log-today-empty-light", dark = false) { TodayEmptySample() }

    @Test
    fun `today without workout dark`() =
        capture("log-today-empty-dark", dark = true) { TodayEmptySample() }

    @Test
    fun `completed session read-only light`() =
        capture("log-completed-readonly-light", dark = false) {
            CardSample(item = completedCard, isReadOnly = true)
        }

    @Test
    fun `completed session read-only dark`() =
        capture("log-completed-readonly-dark", dark = true) {
            CardSample(item = completedCard, isReadOnly = true)
        }

    @Test
    fun `finish blocked without a logged set light`() =
        capture("log-finish-blocked-light", dark = false) { FinishBarSample() }

    @Test
    fun `finish blocked without a logged set dark`() =
        capture("log-finish-blocked-dark", dark = true) { FinishBarSample() }

    @Test
    fun `editing top bar with open menu light`() = capture(
        "log-editing-topbar-menu-light",
        dark = false,
        window = true,
        before = { compose.onNodeWithContentDescription("More options").performClick() }
    ) { TopBarSample() }

    @Test
    fun `editing top bar with open menu dark`() = capture(
        "log-editing-topbar-menu-dark",
        dark = true,
        window = true,
        before = { compose.onNodeWithContentDescription("More options").performClick() }
    ) { TopBarSample() }

    @Test
    fun `card in delete mode with open menu light`() = capture(
        "log-card-delete-menu-light",
        dark = false,
        window = true,
        before = {
            compose.onNodeWithContentDescription("More options for Bench Press").performClick()
            compose.onNodeWithText("Remove sets").performClick()
        }
    ) { CardSample(item = card, isReadOnly = false) }

    @Test
    fun `card in delete mode with open menu dark`() = capture(
        "log-card-delete-menu-dark",
        dark = true,
        window = true,
        before = {
            compose.onNodeWithContentDescription("More options for Bench Press").performClick()
            compose.onNodeWithText("Remove sets").performClick()
        }
    ) { CardSample(item = card, isReadOnly = false) }

    @Test
    fun `leave session dialog light`() = capture(
        "log-leave-session-light",
        dark = false,
        window = true,
        before = {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Jump to today"))
            compose.onNodeWithText("Jump to today").performClick()
        }
    ) { PastSessionSample() }

    @Test
    fun `leave session dialog dark`() = capture(
        "log-leave-session-dark",
        dark = true,
        window = true,
        before = {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Jump to today"))
            compose.onNodeWithText("Jump to today").performClick()
        }
    ) { PastSessionSample() }

    @Test
    fun `delete exercise dialog light`() = capture(
        "log-delete-exercise-light",
        dark = false,
        window = true,
        before = {
            compose.onNodeWithContentDescription("More options for Bench Press").performClick()
            compose.onNodeWithText("Delete exercise").performClick()
        }
    ) { CardSample(item = card, isReadOnly = false) }

    @Test
    fun `delete exercise dialog dark`() = capture(
        "log-delete-exercise-dark",
        dark = true,
        window = true,
        before = {
            compose.onNodeWithContentDescription("More options for Bench Press").performClick()
            compose.onNodeWithText("Delete exercise").performClick()
        }
    ) { CardSample(item = card, isReadOnly = false) }

    @Test
    fun `rest timer preset menu light`() = capture(
        "log-rest-timer-presets-light",
        dark = false,
        window = true,
        before = { compose.onNodeWithText("3:00 ▾").performClick() }
    ) { RestTimerSample() }

    @Test
    fun `rest timer preset menu dark`() = capture(
        "log-rest-timer-presets-dark",
        dark = true,
        window = true,
        before = { compose.onNodeWithText("3:00 ▾").performClick() }
    ) { RestTimerSample() }

    @Test
    fun `empty copy history light`() =
        capture("log-copy-history-empty-light", dark = false, window = true) { CopyHistorySample() }

    @Test
    fun `empty copy history dark`() =
        capture("log-copy-history-empty-dark", dark = true, window = true) { CopyHistorySample() }

    @Test
    fun `notes history tab light`() = capture(
        "log-notes-history-light",
        dark = false,
        window = true,
        before = { compose.onNodeWithText("History (2)").performClick() }
    ) { NotesSample() }

    @Test
    fun `notes history tab dark`() = capture(
        "log-notes-history-dark",
        dark = true,
        window = true,
        before = { compose.onNodeWithText("History (2)").performClick() }
    ) { NotesSample() }

    private fun discardNoteDialog() {
        compose.onNodeWithText("Pause 1 s on the chest.").performTextReplacement("Pause 2 s on the chest.")
        compose.onNodeWithText("Cancel").performClick()
    }

    @Test
    fun `notes discard dialog light`() =
        capture("log-notes-discard-light", dark = false, window = true, before = ::discardNoteDialog) { NotesSample() }

    @Test
    fun `notes discard dialog dark`() =
        capture("log-notes-discard-dark", dark = true, window = true, before = ::discardNoteDialog) { NotesSample() }

    @Test
    fun `post session advance light`() = capture(
        "log-post-session-advance-light",
        dark = false,
        window = true,
        before = {
            compose.onNodeWithText(advanceLabel(periodization))
                .performSemanticsAction(SemanticsActions.OnClick)
        }
    ) { PostSessionSample() }

    @Test
    fun `post session advance dark`() = capture(
        "log-post-session-advance-dark",
        dark = true,
        window = true,
        before = {
            compose.onNodeWithText(advanceLabel(periodization))
                .performSemanticsAction(SemanticsActions.OnClick)
        }
    ) { PostSessionSample() }

    @Test
    fun `backup working light`() {
        val viewModel = backupViewModel()
        // Permanent spinner: setContent kører selv én idle-cyklus, så de ekstra afventninger springes over.
        capture("log-backup-working-light", dark = false, settle = false) { BackupSample(viewModel) }
    }

    @Test
    fun `backup working dark`() {
        val viewModel = backupViewModel()
        capture("log-backup-working-dark", dark = true, settle = false) { BackupSample(viewModel) }
    }

    private fun backupViewModel(): BackupViewModel {
        val viewModel = mockk<BackupViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            BackupViewModel.UiState(isWorking = true)
        )
        return viewModel
    }

    @Composable
    private fun TodayEmptySample() {
        val pagerState = rememberPagerState(initialPage = PAGER_CENTER) { PAGER_PAGE_COUNT }
        WorkoutCalendarContent(
            today = today,
            pagerState = pagerState,
            pageToDate = { page -> today.plusDays((page - PAGER_CENTER).toLong()) },
            dayLabels = emptyMap(),
            pageCache = mapOf(today to WorkoutPageState.empty(today)),
            rotationDays = 8,
            activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
            activeFocusTarget = null,
            expandedStates = remember { mutableStateMapOf<String, Boolean>() },
            isEditingCompletedSession = false,
            uiCurrentPageDate = today,
            onDateSelected = {},
            onSelectedDateTapped = {},
            onBuildScratch = {},
            onImportFromProgram = {},
            onCopyFromHistory = {},
            onGoToToday = {},
            onCellTap = { _, _, _, _ -> },
            onEmptyAction = {},
            onLogSet = { _, _, _ -> },
            onUpdateSet = { _, _, _, _, _ -> },
            onSwap = { _, _ -> },
            onAddSet = { _, _ -> },
            onDeleteSet = { _, _ -> },
            onDeleteExercise = { _, _ -> },
            onSaveNotes = { _, _, _ -> },
            onReorder = { _, _ -> },
            onAddExercise = {},
            onFetchHistoryNotes = { _, _ -> emptyList() },
            onSetExerciseRestSeconds = { _, _ -> },
            muscleVolumes = persistentListOf()
        )
    }

    @Composable
    private fun CardSample(item: ExerciseWithSets, isReadOnly: Boolean) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            ExerciseGridCard(
                item = item,
                activeFocusTarget = null,
                isExpanded = true,
                onToggleExpand = {},
                activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
                onCellTap = { _, _, _, _ -> },
                onLogSet = { _, _ -> },
                onUpdateSet = { _, _, _, _ -> },
                onSwap = {},
                onAddSet = {},
                onDeleteSet = {},
                onDeleteExercise = {},
                onSaveNotes = {},
                today = today,
                isReadOnly = isReadOnly
            )
        }
    }

    @Composable
    private fun FinishBarSample() {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            FinishWorkoutBar(loggedSetCount = 0, onFinish = {})
        }
    }

    @Composable
    private fun TopBarSample() {
        Column(modifier = Modifier.fillMaxSize()) {
            WorkoutLogTopBar(
                title = "Upper/Lower Bench",
                subtitle = "Intensification · Wk 3 · Editing · Push A",
                state = ScaffoldUiState(
                    hasActiveWorkout = false,
                    isCurrentPageCompleted = true,
                    isEditingCompletedSession = true,
                    currentPageDate = today.minusDays(1),
                    currentPageIsToday = false,
                    currentPageDayType = "Push A"
                ),
                canFinish = false,
                onSettingsClick = {},
                onFinishClick = {},
                onEditTargetsClick = {},
                onEditSetsClick = {},
                onDeleteClick = {}
            )
        }
    }

    @Composable
    private fun PastSessionSample() {
        var showLeaveDialog by remember { mutableStateOf(false) }
        if (showLeaveDialog) {
            IronLogConfirmDialog(
                title = "Leave this session?",
                body = "Your logged sets and notes are saved automatically.",
                confirmLabel = "Jump to today",
                onConfirm = { showLeaveDialog = false },
                onDismiss = { showLeaveDialog = false },
                dismissLabel = "Stay",
                destructive = false,
                icon = Lucide.CalendarX2
            )
        }
        WorkoutSessionScreen(
            pageState = pastPage,
            activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
            activeFocusTarget = null,
            isToday = false,
            today = today,
            onCellTap = { _, _, _, _ -> },
            onEmptyAction = {},
            onLogSet = { _, _ -> },
            onUpdateSet = { _, _, _, _ -> },
            onSwap = {},
            onAddSet = {},
            onDeleteSet = {},
            onDeleteExercise = {},
            onSaveNotes = { _, _ -> },
            onSetExerciseRestSeconds = { _, _ -> },
            onReorder = {},
            onAddExercise = {},
            setsEditable = false,
            expandedStates = remember { mutableStateMapOf("ex_bench_1" to true) },
            onGoToToday = { showLeaveDialog = true }
        )
    }

    @Composable
    private fun RestTimerSample() {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            RestTimerBar(
                secondsRemaining = 102,
                selectedDuration = 180,
                onPresetSelected = {},
                onAdd30 = {},
                onSkip = {}
            )
        }
    }

    @Composable
    private fun CopyHistorySample() {
        CopyHistoryBottomSheet(
            sessions = emptyList(),
            summaries = emptyMap(),
            targetDate = today,
            today = today,
            onSelect = {},
            onDismiss = {}
        )
    }

    @Composable
    private fun NotesSample() {
        ExerciseNotesSheet(
            exerciseName = "Bench Press",
            initialNotes = "Pause 1 s on the chest.",
            exerciseId = 1L,
            onDismiss = {},
            onSaveNotes = {},
            onFetchHistoryNotes = {
                // Fixed dates far from `today`: a newer date would grow a week tag in the golden.
                listOf(
                    "Fri, Aug 14, 2026" to "Pause reps felt crisp.",
                    "Fri, Aug 7, 2026" to "Elbow flared on the last set."
                )
            },
            today = today
        )
    }

    @Composable
    private fun PostSessionSample() {
        PostSessionFlashScreen(
            summary = summary,
            isToday = true,
            activePeriodization = periodization,
            weekSessionsDone = 5,
            weekSessionsTotal = 5,
            onAdvanceWeek = {},
            onExport = {},
            onNavigateToBackup = {},
            onSaveMetrics = { _, _, _, _ -> },
            onDone = {}
        )
    }

    @Composable
    private fun BackupSample(viewModel: BackupViewModel) {
        BackupScreen(
            onBack = {},
            viewModel = viewModel,
            nowMillis = 1_792_929_600_000L
        )
    }
}
