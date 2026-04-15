package com.example.mymenuapp.ui.screens.training.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.MuscleVolumeStats
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.AiCoachingFocus
import com.example.mymenuapp.domain.AiExerciseDetail
import com.example.mymenuapp.domain.AiPromptBuilder
import com.example.mymenuapp.domain.AnalyticsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject


enum class AiCoachingFocus {
    STRENGTH,
    HYPERTROPHY,
    PLATEAU_BREAKER
}

data class AiWorkoutSession(
    val workout: PlannedWorkout,
    val exercises: List<AiExerciseDetail>,
    val programName: String?,
    val dayName: String?,
    val weekNumber: Int?,
    val program: ProgramTemplate?
)

data class AiExerciseDetail(
    val exerciseName: String,
    val sets: List<SetInput>,
    val fatigueStatus: AnalyticsCalculator.FatigueStatus?,
    val fatigueDropPercent: Double?
)


data class AiExportUiState(
    val isLoading: Boolean = true,
    val selectedFocus: AiCoachingFocus = AiCoachingFocus.STRENGTH,
    val generatedPrompt: String = "",
    val hasAcceptedPrivacy: Boolean = false,
    val showPrivacyDialog: Boolean = false,
    val selectedDateRange: Pair<LocalDate, LocalDate>? = null
)

@HiltViewModel
class AiExportViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val programRepository: ProgramRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val programDao: ProgramDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiExportUiState())
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()

    init {
        checkPrivacyStatus()
        generatePrompt(AiCoachingFocus.STRENGTH, getDefaultDateRange())
    }

    private fun checkPrivacyStatus() {
        viewModelScope.launch {
            val prefs = userPrefsRepository.userPreferencesFlow.first()
            _uiState.update { it.copy(hasAcceptedPrivacy = prefs.hasSeenAiDisclaimer) }
        }
    }

    private fun getDefaultDateRange(): Pair<LocalDate, LocalDate> {
        val end = LocalDate.now()
        return end.minusWeeks(4) to end
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        _uiState.update { it.copy(selectedDateRange = start to end) }
        generatePrompt(_uiState.value.selectedFocus, start to end)
    }

    fun resetToDefaultDateRange() {
        _uiState.update { it.copy(selectedDateRange = null) }
        generatePrompt(_uiState.value.selectedFocus, getDefaultDateRange())
    }

    fun onFocusChanged(focus: AiCoachingFocus) {
        _uiState.update { it.copy(selectedFocus = focus) }
        val range = _uiState.value.selectedDateRange ?: getDefaultDateRange()
        generatePrompt(focus, range)
    }

    fun onShareClicked() {
        _uiState.update { it.copy(showPrivacyDialog = !_uiState.value.hasAcceptedPrivacy) }
    }

    fun acceptPrivacy() {
        viewModelScope.launch {
            userPrefsRepository.setHasSeenAiDisclaimer(true)
            _uiState.update { it.copy(hasAcceptedPrivacy = true, showPrivacyDialog = false) }
        }
    }

    fun dismissPrivacyDialog() {
        _uiState.update { it.copy(showPrivacyDialog = false) }
    }

    private fun generatePrompt(focus: AiCoachingFocus, dateRange: Pair<LocalDate, LocalDate>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val (start, end) = dateRange
            val totalWeeks = ChronoUnit.WEEKS.between(start, end).coerceAtLeast(1).toDouble()

            val workoutsInRange = analyticsRepository.getCompletedWorkoutsInRange(start, end)
            val activeProgram = trainingProgramRepository.getFirstProgram()

            val programCache = mutableMapOf<Long, ProgramTemplate?>()
            val dayCache = mutableMapOf<Long, WorkoutDayTemplate?>()

            var totalTonnage = 0.0
            val tonnagePerSession = mutableListOf<Double>()
            val bestE1RMPerExercise = mutableMapOf<Long, Pair<String, Double>>()
            val intensityReadings = mutableListOf<Double>()

            val sessionList = mutableListOf<AiWorkoutSession>()

            for (workout in workoutsInRange) {
                val plannedExercises = workoutRepository.getExercisesForWorkout(workout.id)
                val plannedExerciseIds = plannedExercises.map { it.id }
                val currentSetsMap = workoutRepository.getCurrentSetsForExercises(plannedExerciseIds)

                var sessionTonnage = 0.0

                val aiExerciseDetails = plannedExercises.mapNotNull { pe ->
                    val sets = currentSetsMap[pe.id]?.filter { it.isCompleted } ?: emptyList()
                    if (sets.isEmpty()) return@mapNotNull null

                    val template = exerciseRepository.getExerciseById(pe.exerciseId)

                    sessionTonnage += sets.sumOf { it.weight * it.reps }

                    val sessionBestE1RM = sets.maxOfOrNull { it.estimated1RM } ?: 0.0
                    if (sessionBestE1RM > 0.0) {
                        val current = bestE1RMPerExercise[pe.exerciseId]
                        if (current == null || sessionBestE1RM > current.second) {
                            bestE1RMPerExercise[pe.exerciseId] =
                                (template?.name ?: "Unknown") to sessionBestE1RM
                        }
                        val heaviestSetWeight = sets.maxOf { it.weight }
                        intensityReadings.add((heaviestSetWeight / sessionBestE1RM) * 100.0)
                    }

                    var fatigueStatus: AnalyticsCalculator.FatigueStatus? = null
                    var fatigueDropPercent: Double? = null
                    if (sessionBestE1RM > 0.0) {
                        val historicalPR = workoutRepository.getPersonalRecordForExercise(pe.exerciseId)
                        if (historicalPR != null && historicalPR > 0.0) {
                            fatigueStatus = AnalyticsCalculator.checkFatigue(sessionBestE1RM, historicalPR)
                            fatigueDropPercent = ((historicalPR - sessionBestE1RM) / historicalPR) * 100.0
                        }
                    }

                    AiExerciseDetail(
                        exerciseName = template?.name ?: "Unknown",
                        sets = sets,
                        fatigueStatus = fatigueStatus,
                        fatigueDropPercent = fatigueDropPercent
                    )
                }

                if (aiExerciseDetails.isNotEmpty()) {
                    totalTonnage += sessionTonnage
                    tonnagePerSession.add(sessionTonnage)

                    val program = programCache[workout.programId]
                        ?: programRepository.getProgramById(workout.programId)
                            .also { programCache[workout.programId] = it }
                    val day = dayCache[workout.dayId]
                        ?: programDao.getWorkoutDayById(workout.dayId)
                            .also { dayCache[workout.dayId] = it }
                    val weekNumber = day?.orderIndex?.let { (it / 7) + 1 }

                    sessionList.add(
                        AiWorkoutSession(
                            workout = workout,
                            exercises = aiExerciseDetails,
                            programName = program?.name,
                            dayName = day?.name,
                            weekNumber = weekNumber,
                            program = program
                        )
                    )
                }
            }

            // Muskelgruppe-sæt over hele perioden (start → end, ikke kun én uge)
            val muscleStats = analyticsRepository.getMuscleVolume(
                weekStart = start,
                weekEnd = end
            ).first()

            val basePrompt = AiPromptBuilder.buildPrompt(focus, sessionList)
            val summarySection = buildSummarySection(
                start = start,
                end = end,
                totalWeeks = totalWeeks,
                sessionCount = sessionList.size,
                totalTonnage = totalTonnage,
                avgTonnagePerSession = if (tonnagePerSession.isNotEmpty()) tonnagePerSession.average() else 0.0,
                muscleStats = muscleStats,
                bestE1RMPerExercise = bestE1RMPerExercise.values.sortedByDescending { it.second },
                avgIntensityPercent = if (intensityReadings.isNotEmpty()) intensityReadings.average() else 0.0
            )

            _uiState.update { it.copy(generatedPrompt = "$basePrompt\n\n$summarySection", isLoading = false) }
        }
    }

    private fun buildSummarySection(
        start: LocalDate,
        end: LocalDate,
        totalWeeks: Double,
        sessionCount: Int,
        totalTonnage: Double,
        avgTonnagePerSession: Double,
        muscleStats: List<MuscleVolumeStats>,
        bestE1RMPerExercise: List<Pair<String, Double>>,
        avgIntensityPercent: Double
    ): String = buildString {
        appendLine("=== PERIOD SUMMARY ($start → $end) ===")
        appendLine("Workouts: $sessionCount (${"%.1f".format(sessionCount / totalWeeks)}/week)")
        appendLine("Total tonnage: ${"%.0f".format(totalTonnage)} kg  |  Avg/session: ${"%.0f".format(avgTonnagePerSession)} kg")
        if (avgIntensityPercent > 0.0) {
            appendLine("Avg intensity: ${"%.1f".format(avgIntensityPercent)}% of e1RM")
        }

        if (muscleStats.isNotEmpty()) {
            appendLine()
            appendLine("MUSCLE GROUP SETS (period total / per week):")
            muscleStats.sortedByDescending { it.hardSets }.forEach { stat ->
                val perWeek = stat.hardSets / totalWeeks
                appendLine(
                    "  ${stat.muscleGroup.name.padEnd(14)} ${stat.hardSets.toString().padStart(2)} sets" +
                            "  (${"%.1f".format(perWeek)}/wk)"
                )
            }
        }

        if (bestE1RMPerExercise.isNotEmpty()) {
            appendLine()
            appendLine("BEST e1RM THIS PERIOD:")
            bestE1RMPerExercise.take(8).forEach { (name, e1rm) ->
                appendLine("  ${name.padEnd(30)} ${"%.1f".format(e1rm)} kg")
            }
        }
    }
}