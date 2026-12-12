package com.example.mymenuapp.ui.screens.training.log

import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import java.time.DayOfWeek
import java.time.LocalDate

private const val MAX_PAGE_CACHE_SIZE = 30

internal fun addPageToCacheLimited(
    currentCache: ImmutableMap<LocalDate, WorkoutPageState>,
    date: LocalDate,
    pageState: WorkoutPageState,
    visibleDates: Set<LocalDate> = emptySet(),
    today: LocalDate = LocalDate.now()
): Pair<ImmutableMap<LocalDate, WorkoutPageState>, List<LocalDate>> {
    var newCache =
        (currentCache as PersistentMap<LocalDate, WorkoutPageState>).put(date, pageState)
    if (newCache.size > MAX_PAGE_CACHE_SIZE) {
        val weekStart = today.with(DayOfWeek.MONDAY)
        val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
        val protected = weekDates + today + date + visibleDates + visibleDates.flatMap {
            listOf(
                it.minusDays(1), it.plusDays(1)
            )
        }
        val candidates = newCache.filterKeys { it !in protected }
        if (candidates.isNotEmpty()) {
            val oldestEntry = candidates.minByOrNull { (_, state) -> state.loadedAt }
            oldestEntry?.let { (key, _) ->
                newCache = newCache.remove(key)
                return newCache to listOf(key)
            }
        }
    }
    return newCache to emptyList()
}

internal fun uiMetaSnapshotOf(s: WorkoutSessionState): UiMetaSnapshot = UiMetaSnapshot(
    showSurvey = s.showSurvey,
    showTargetEditor = s.showTargetEditor,
    showUndoSnackbar = s.showUndoSnackbar,
    errorMessage = s.errorMessage,
    currentPageDate = s.currentPageDate,
    activeProgramPeriodization = s.activeProgramPeriodization,
    restTimerDuration = s.restTimerDuration,
    isDeletingWorkout = s.isDeletingWorkout,
    showTemplateOverwriteDialog = s.showTemplateOverwriteDialog,
    isSessionFinished = s.isSessionFinished,
    sessionSummary = s.sessionSummary,
    nextDayTemplateId = s.nextDayTemplateId,
    muscleGroupTargetBaselines = s.muscleGroupTargetBaselines,
    exercisePickerQuery = s.exercisePickerQuery,
    exercisePickerResults = s.exercisePickerResults,
    exercisePickerSelected = s.exercisePickerSelected,
    availableTemplatesByProgram = s.availableTemplatesByProgram,
    showCopyOverwriteDialog = s.showCopyOverwriteDialog,
    pendingCopyTargetDate = s.pendingCopyTargetDate,
    isEditingCompletedSession = s.isEditingCompletedSession,
    weekSessionsDone = s.weekSessionsDone,
    weekSessionsTotal = s.weekSessionsTotal,
    lastBackupAt = s.lastBackupAt,
    nextSessionTargets = s.nextSessionTargets,
    programStatusKnown = s.programStatusKnown,
    favoriteExerciseIds = s.favoriteExerciseIds,
    plate25KgEnabled = s.plate25KgEnabled,
    plate125KgEnabled = s.plate125KgEnabled,
    isHistoricalSummary = s.isHistoricalSummary,
    completedReportWorkout = s.completedReportWorkout,
    checkedWarmupStepsByExercise = s.checkedWarmupStepsByExercise
)

internal fun initialUiMetaSnapshot(today: LocalDate = LocalDate.now()): UiMetaSnapshot =
    UiMetaSnapshot(
        showSurvey = false,
        showTargetEditor = false,
        showUndoSnackbar = false,
        errorMessage = null,
        currentPageDate = today,
        activeProgramPeriodization = null,
        restTimerDuration = 180,
        isDeletingWorkout = false,
        showTemplateOverwriteDialog = false,
        isSessionFinished = false,
        sessionSummary = null,
        nextDayTemplateId = null,
        muscleGroupTargetBaselines = persistentMapOf(),
        exercisePickerQuery = "",
        exercisePickerResults = persistentMapOf(),
        exercisePickerSelected = persistentSetOf(),
        availableTemplatesByProgram = persistentMapOf(),
        showCopyOverwriteDialog = false,
        pendingCopyTargetDate = null,
        isEditingCompletedSession = false,
        weekSessionsDone = 0,
        weekSessionsTotal = 0,
        nextSessionTargets = persistentListOf()
    )
