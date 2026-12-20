package com.example.ironlog.ui.screens.training.log

import androidx.compose.runtime.Immutable
import com.example.ironlog.data.local.ExerciseDao
import com.example.ironlog.data.models.DayLabel
import com.example.ironlog.data.models.Exercise
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.PlannedExercise
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.data.models.ProgramTemplate
import com.example.ironlog.data.models.SetInput
import com.example.ironlog.data.models.WorkoutDayTemplate
import com.example.ironlog.data.repository.SessionStats
import com.example.ironlog.domain.AnalyticsCalculator
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.HoldReason
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.domain.ProgressionStrategy
import com.example.ironlog.domain.ResetSlotAdjustment
import com.example.ironlog.domain.SessionVerdict
import com.example.ironlog.domain.WeekConfig
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import java.time.LocalDate

@Immutable
data class MuscleVolume(
    val muscleGroup: MuscleGroup,
    val hardSetsDone: Int,
    val weeklyTarget: Int = 12,
    val isAutoAdjusted: Boolean = false
)

@Immutable
data class NextUpExercisePreview(
    val name: String,
    val targetSets: Int,
    val targetReps: Int,
    val primaryMuscles: ImmutableList<MuscleGroup> = persistentListOf()
)

@Immutable
data class NextUpPreview(
    val dayId: Long,
    val dayName: String,
    val rotationDays: Int,
    val exercises: ImmutableList<NextUpExercisePreview> = persistentListOf(),
    val targetMuscles: ImmutableList<MuscleGroup> = persistentListOf()
)

@Immutable
data class PreviousSetUi(
    val weight: Double,
    val reps: Int,
    val rpe: Float?
)

@Immutable
data class ExerciseWithSets(
    val blockBest1RM: Double = 0.0,
    val progressionPreset: ProgressionPreset = ProgressionPreset.BLOCK_DEFAULT,
    val clientId: String,
    val exercise: PlannedExercise,
    val template: Exercise?,
    val sets: ImmutableList<SetInput>,
    val history: ImmutableList<SetInput> = persistentListOf(),
    val previousSetsByNumber: ImmutableMap<Int, PreviousSetUi> = persistentMapOf(),
    val suggestedWeight: Double? = null,
    val isPrInSession: Boolean = false,
    val historicalBest1RM: Double = 0.0,
    val nextSessionTargetWeight: Double? = null,
    val nextSessionTargetReps: Int? = null,
    val nextSessionTargetRpe: Float? = null,
    val progressionStrategy: ProgressionStrategy? = null,
    val targetDisplay: String? = null
) {
    // Quick setup note from the exercise's template data (Exercise.notes).
    val setupCue: String? get() = template?.notes?.takeIf { it.isNotBlank() }
}

// The numbers written to `nextSessionTarget*` when the session was finished.
@Immutable
data class NextSessionTargetUi(
    val exerciseName: String,
    val weight: Double,
    val reps: Int,
    val rpe: Float,
    // HOLD because a governing set has no RPE.
    val isRpeMissing: Boolean = false,
    // What this session earned; the card names it instead of implying the weight moved.
    val verdict: SessionVerdict = SessionVerdict.HOLD,
    // Why a HOLD held, so the card can name it; null when the weight moved.
    val holdReason: HoldReason? = null,
    // Short sessions in a row ending with this one; the weight drops from the second.
    val failureStreak: Int = 0,
    // Weight the session started at; null when unknown.
    val oldWeight: Double? = null,
    // Which way the weight moves, independent of [verdict] (a REGRESS can hold the weight).
    val direction: WeightDirection = WeightDirection.SAME
)

enum class WeightDirection { UP, SAME, DOWN }

// Travels with the snackbar that offers to undo it, so two quick deletes cannot cross wires.
data class SetUndoPayload(
    val date: LocalDate,
    val deletedSet: SetInput,
    val originalOrder: List<Long>,
    val removedZombies: List<SetInput> = emptyList()
)

// A swap that kept logged sets by adding a new row; [WorkoutSessionViewModel.undoSwap] reverses it.
@Immutable
data class SwapUndoPayload(
    val date: LocalDate,
    val originalPlannedExerciseId: Long,
    val newPlannedExerciseId: Long,
    val removedSets: List<SetInput>,
    val originalTargetSets: Int
)

// What [WorkoutSessionViewModel.undoAdvanceWeek] needs to put the program back after a week skip.
@Immutable
data class WeekAdvanceUndoPayload(
    val programId: Long,
    val previousBlockType: BlockType,
    val previousWeekInBlock: Int,
    val previousCurrentWeek: Int,
    val newBlockType: BlockType,
    val newWeekInBlock: Int,
    val straightSetsDropPct: Int = 0,
    val resetSlotAdjustments: List<ResetSlotAdjustment> = emptyList()
)

@Immutable
data class DeletedExerciseInfo(
    val exercise: ExerciseWithSets?,
    val index: Int,
    val date: LocalDate,
    val plannedExerciseId: Long = exercise?.exercise?.id ?: 0L
)

@Immutable
data class ExercisePickerState(
    val query: String = "",
    val results: ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>> = persistentMapOf(),
    val selectedIds: ImmutableSet<Long> = persistentSetOf()
)

@Immutable
data class FocusTarget(
    val exerciseId: Long,
    val setNumber: Int,
    val timestamp: Long = System.currentTimeMillis(),
    // False for a target seeded on page load; revealing it would collapse date strip, muscle bar and bottom nav.
    val reveal: Boolean = true
)

@Immutable
data class WorkoutPageState(
    val date: LocalDate,
    val isLoading: Boolean = true,
    val workout: PlannedWorkout? = null,
    val exercises: ImmutableList<ExerciseWithSets> = persistentListOf(),
    val totalVolume: Double = 0.0,
    val hasWorkout: Boolean = false,
    val loadedAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun loading(date: LocalDate) = WorkoutPageState(date = date, isLoading = true)
        fun empty(date: LocalDate) =
            WorkoutPageState(date = date, isLoading = false, hasWorkout = false)
    }
}

@Immutable
data class ScaffoldUiState(
    val hasActiveWorkout: Boolean = false,
    val hasUncompletedWorkout: Boolean = false,
    val activeProgramPeriodization: ProgramPeriodization? = null,
    val isCurrentPageCompleted: Boolean = false,        // gate topbar \"Edit Sets\"
    val isEditingCompletedSession: Boolean = false,     // topbar menu-text + indicator
    // Expanding a card hides both the muscle strip and date strip, so the top bar's subtitle is the only date left; isToday lets it stay quiet on today.
    val currentPageDate: LocalDate? = null,
    val currentPageIsToday: Boolean = true,
    // Day type for the top bar, read from the page's own workout, not [dayLabels].
    val currentPageDayType: String? = null,
    // The report covers the page; `setEditCompletedSession(true)` does not clear this.
    val isSessionFinished: Boolean = false,
    // An expanded card hides the bottom bar, date strip and muscle bar.
    val isExerciseCardExpanded: Boolean = false,
    // The numpad covers the bottom; the finish bar is hidden.
    val isNumpadOpen: Boolean = false,
    val loggedSetCount: Int = 0,
    val everySetLogged: Boolean = false
) {
    // No session-editing action while the report is up; asserted by JVM test.
    val canEditSets: Boolean get() = isCurrentPageCompleted && !isSessionFinished
    val canDeleteWorkout: Boolean
        get() = (hasActiveWorkout || hasUncompletedWorkout || isEditingCompletedSession) && !isSessionFinished
}

@Immutable
data class UiMetaSnapshot(
    val showSurvey: Boolean,
    val showTargetEditor: Boolean,
    val showUndoSnackbar: Boolean,
    val errorMessage: String?,
    val currentPageDate: LocalDate,
    val activeProgramPeriodization: ProgramPeriodization?,
    val restTimerDuration: Int,
    val isDeletingWorkout: Boolean,
    val showTemplateOverwriteDialog: Boolean,
    val isSessionFinished: Boolean,
    val sessionSummary: AnalyticsCalculator.SessionSummary?,
    val nextDayTemplateId: Long?,
    val muscleGroupTargetBaselines: ImmutableMap<MuscleGroup, Int>,
    val exercisePickerQuery: String,
    val exercisePickerResults: ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>,
    val exercisePickerSelected: ImmutableSet<Long>,
    val availableTemplatesByProgram: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>>,
    val showCopyOverwriteDialog: Boolean,
    val pendingCopyTargetDate: LocalDate?,
    val isEditingCompletedSession: Boolean,
    val weekSessionsDone: Int,
    val weekSessionsTotal: Int,
    // Wall-clock millis of the last full backup, null = never; defaulted so initialValue need not name it.
    val lastBackupAt: Long? = null,
    val nextSessionTargets: ImmutableList<NextSessionTargetUi> = persistentListOf(),
    // True when the active program is loaded (even if none); before that no empty state without a program is shown.
    val programStatusKnown: Boolean = false,
    val favoriteExerciseIds: ImmutableSet<Long> = persistentSetOf(),
    val plate25KgEnabled: Boolean = false,
    val plate125KgEnabled: Boolean = true,
    val isHistoricalSummary: Boolean = false,
    val completedReportWorkout: PlannedWorkout? = null,
    val checkedWarmupStepsByExercise: ImmutableMap<Long, ImmutableSet<Int>> = persistentMapOf()
)

@Immutable
data class WorkoutSessionState(
    val isDeletingWorkout: Boolean = false,
    val recentCompletedSessions: ImmutableList<PlannedWorkout> = persistentListOf(),
    val recentSessionSummaries: ImmutableMap<Long, SessionStats> = persistentMapOf(),
    val dayLabels: ImmutableMap<LocalDate, DayLabel> = persistentMapOf(),
    val muscleGroupTargetBaselines: ImmutableMap<MuscleGroup, Int> = persistentMapOf(),
    val currentPageDate: LocalDate = LocalDate.now(),
    val errorMessage: String? = null,
    val deletedDate: LocalDate? = null,
    val showTargetEditor: Boolean = false,
    val deletedExerciseId: Long? = null,
    val showUndoSnackbar: Boolean = false,
    val exercisePickerQuery: String = "",
    val exercisePickerResults: ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>> = persistentMapOf(),
    val exercisePickerSelected: ImmutableSet<Long> = persistentSetOf(),
    val restTimerDuration: Int = 180,
    val availableTemplatesByProgram: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>> = persistentMapOf(),
    val pageCache: ImmutableMap<LocalDate, WorkoutPageState> = persistentMapOf(),
    val pendingSwapPlannedExerciseId: Long? = null,
    val showSurvey: Boolean = false,
    val sessionStartTime: Long = 0L,
    val isSessionFinished: Boolean = false,
    val sessionSummary: AnalyticsCalculator.SessionSummary? = null,
    val nextDayTemplateId: Long? = null,
    val activeProgramPeriodization: ProgramPeriodization? = null,
    val showTemplateOverwriteDialog: Boolean = false,
    val pendingTemplateDayId: Long? = null,
    val pendingTemplateDate: LocalDate? = null,
    val showCopyOverwriteDialog: Boolean = false,
    val pendingCopySourceDate: LocalDate? = null,
    val pendingCopyTargetDate: LocalDate? = null,
    val isEditingCompletedSession: Boolean = false,
    val weekSessionsDone: Int = 0,
    val weekSessionsTotal: Int = 0,
    val lastBackupAt: Long? = null,
    val nextSessionTargets: ImmutableList<NextSessionTargetUi> = persistentListOf(),
    val programStatusKnown: Boolean = false,
    val nextUpPreview: NextUpPreview? = null,
    val favoriteExerciseIds: ImmutableSet<Long> = persistentSetOf(),
    val plate25KgEnabled: Boolean = false,
    val plate125KgEnabled: Boolean = true,
    val isHistoricalSummary: Boolean = false,
    val completedReportWorkout: PlannedWorkout? = null,
    val checkedWarmupStepsByExercise: ImmutableMap<Long, ImmutableSet<Int>> = persistentMapOf(),
)


@Immutable
data class ActiveInputTarget(
    val exerciseId: Long,
    val setId: Long,
    val type: AdjustType,
    val currentValue: String,
    val isFirstKeystroke: Boolean = true,
    val weightIncrement: Double = 2.5,
    // Typed weight is more than twice the heaviest earlier lift: accepted, but the UI should echo it.
    val weightEcho: Boolean = false
)

@Immutable
data class ToggleMutation(
    val exercises: ImmutableList<ExerciseWithSets>,
    val totalVolume: Double,
    val focusTarget: FocusTarget?,
    val isFirstComplete: Boolean,
    val backoffsToPersist: List<SetInput>,
    val backoffsToRemove: List<Long>,
    val didUndoSet1: Boolean,
    val allSetsLogged: Boolean,
    // A tick on a loaded exercise at 0 kg is refused; nothing in the mutation is to be applied.
    val rejectedZeroWeight: Boolean = false
)

@Immutable
data class ProgramPeriodization(
    val programId: Long,
    val programName: String,
    val blockType: BlockType,
    val weekInBlock: Int,
    val currentWeek: Int,
    val progressionScheme: String
) {
    val weekConfig: WeekConfig get() = blockType.weekConfig(weekInBlock)

    val isLastWeekInBlock: Boolean get() = weekInBlock >= blockType.maxWeeks
    val nextBlockType: BlockType get() = if (isLastWeekInBlock) blockType.nextBlock() else blockType
    val nextWeekInBlock: Int get() = if (isLastWeekInBlock) 1 else weekInBlock + 1
}

internal data class BackoffKey(val date: LocalDate, val tempId: Long)
