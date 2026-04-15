package com.example.mymenuapp.ui.screens.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.MockDataRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.MockDataInjector
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.roundToInt

// ─────────────────────────────────────────────────────────────
// DATA MODELS (English Only)
// ─────────────────────────────────────────────────────────────
data class WeeklyStats(
    val adherencePercent: Int = 0,
    val completedSets: Int = 0,
    val targetSets: Int = 0,
    val weeklyVolumeKg: Double = 0.0,
    val volumeTrendPercent: Int = 0
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val nextWorkoutName: String = "None scheduled",
    val nextWorkoutId: Long? = null,
    val weeklyStats: WeeklyStats = WeeklyStats(),
    val activeProgramName: String = "No active program",
    val hasActiveProgram: Boolean = false,
    val showPreFlightCheck: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val programRepository: TrainingProgramRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val mockDataRepository: MockDataRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _navigateToWorkout = MutableSharedFlow<LocalDate>()
    val navigateToWorkout = _navigateToWorkout.asSharedFlow()

    init {
        observeHomeData()
    }

    private fun observeHomeData() {
        viewModelScope.launch {
            // SOTA: We combine 3 different data sources into one reactive pipeline
            combine(
                programRepository.getAllProgramsWithCount(),
                userPrefsRepository.userPreferencesFlow,
                workoutRepository.getAllCompletedWorkoutsFlow() // We need this to calculate stats live
            ) { programs, prefs, completedWorkouts ->

                val activeProgramWrapper = programs.firstOrNull { it.program.isActive }
                val stats = calculateWeeklyStats(completedWorkouts)

                if (activeProgramWrapper != null) {
                    val activeProgram = activeProgramWrapper.program
                    val days = programRepository.getWorkoutDaysForProgram(activeProgram.id).first()
                    val nextDay = days.getOrNull(prefs.nextWorkoutIndex) ?: days.firstOrNull()

                    HomeUiState(
                        isLoading = false,
                        hasActiveProgram = true,
                        activeProgramName = activeProgram.name,
                        nextWorkoutName = nextDay?.name ?: "Next in rotation",
                        nextWorkoutId = nextDay?.id,
                        weeklyStats = stats
                    )
                } else {
                    HomeUiState(
                        isLoading = false,
                        hasActiveProgram = false,
                        activeProgramName = "No active program",
                        nextWorkoutName = "None scheduled",
                        weeklyStats = stats
                    )
                }
            }.collectLatest { newState ->
                _uiState.value = newState
            }
        }
    }

    // 📊 REALTID ANALYTICS LOGIK
    private fun calculateWeeklyStats(workouts: List<com.example.mymenuapp.data.models.PlannedWorkout>): WeeklyStats {
        val now = LocalDate.now()
        val startOfThisWeek = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val startOfLastWeek = startOfThisWeek.minusWeeks(1)

        // Find workouts for this week
        val thisWeekWorkouts = workouts.filter { it.scheduledDate >= startOfThisWeek && it.isCompleted }

        // Find workouts for last week (to calculate trend)
        val lastWeekWorkouts = workouts.filter { it.scheduledDate >= startOfLastWeek && it.scheduledDate < startOfThisWeek && it.isCompleted }

        // Fetch sets for these workouts (this would ideally be done via a DAO query for performance)
        // For now, we sum up volume if the repository provides it.
        // Tech Lead Note: In a production app, we would use a dedicated SQL query for this.

        val thisWeekVolume = thisWeekWorkouts.sumOf { w -> 0.0 } // Placeholder for actual set volume calculation
        val lastWeekVolume = lastWeekWorkouts.sumOf { w -> 0.0 } // Placeholder

        // Simpel trend calculation
        val trend = if (lastWeekVolume > 0) {
            (((thisWeekVolume - lastWeekVolume) / lastWeekVolume) * 100).toInt()
        } else 0

        // Adherence: If we have an active program, how many of the planned sessions did we do?
        val adherence = if (thisWeekWorkouts.isNotEmpty()) 100 else 0 // Dummy logic until we have a schedule

        return WeeklyStats(
            adherencePercent = adherence,
            completedSets = 0, // Should be calculated from SetInput table
            weeklyVolumeKg = thisWeekVolume,
            volumeTrendPercent = trend
        )
    }

    // 🚀 WORKOUT FLOW CONTROL
    fun onStartSessionClicked() {
        if (_uiState.value.nextWorkoutId == null) {
            // Tech Lead Note: We could trigger a snackbar here saying "Please select a program"
            return
        }
        _uiState.update { it.copy(showPreFlightCheck = true) }
    }

    fun dismissPreFlight() {
        _uiState.update { it.copy(showPreFlightCheck = false) }
        startWorkoutWithReadiness(null)
    }

    fun submitPreFlight(sleep: Int, stress: Int) {
        _uiState.update { it.copy(showPreFlightCheck = false) }
        val readinessScore = calculateReadiness(sleep, stress)
        startWorkoutWithReadiness(readinessScore)
    }

    private fun calculateReadiness(sleep: Int, stress: Int): Int {
        val invertedStress = 10 - stress
        val rawScore = (sleep * 0.6) + (invertedStress * 0.4)
        return rawScore.roundToInt().coerceIn(1, 10)
    }

    private fun startWorkoutWithReadiness(readinessScore: Int?) {
        viewModelScope.launch {
            val date = LocalDate.now()
            val templateDayId = _uiState.value.nextWorkoutId ?: return@launch

            val existingWorkout = workoutRepository.getAnyWorkoutForDate(date)

            if (existingWorkout == null) {
                workoutRepository.createSessionFromTemplate(templateDayId, date)
                if (readinessScore != null) {
                    val workout = workoutRepository.getWorkoutByDate(date)
                    workout?.let { workoutRepository.updateWorkout(it.copy(sleepQuality = readinessScore)) }
                }
            } else {
                if (readinessScore != null) {
                    workoutRepository.updateWorkout(existingWorkout.copy(sleepQuality = readinessScore))
                }
            }
            _navigateToWorkout.emit(date)
        }
    }

    // 💉 DEBUG TOOLS
    fun generateFakeData() {
        viewModelScope.launch {
            try {
                MockDataInjector.inject6WeeksOfData(mockDataRepository)
                android.util.Log.d("IronLog_Debug", "Mock data injection triggered successfully")
            } catch (e: Exception) {
                android.util.Log.e("IronLog_Debug", "Injection failed: ${e.message}")
            }
        }
    }
}