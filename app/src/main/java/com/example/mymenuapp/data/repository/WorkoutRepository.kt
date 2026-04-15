package com.example.mymenuapp.data.repository

import androidx.room.Transaction
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.SetMetricsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val programDao: ProgramDao
) {

    fun getAllCompletedWorkoutsFlow(): Flow<List<PlannedWorkout>> =
        workoutDao.getAllCompletedWorkouts()

    // ═══════════════════════════════════════════════════════════
    // SYNC QUERIES (One-shot med IO dispatcher)
    // ═══════════════════════════════════════════════════════════

    suspend fun getWorkoutByDate(date: LocalDate): PlannedWorkout? =
        withContext(Dispatchers.IO) {
            workoutDao.getWorkoutByDate(date)
        }


    suspend fun getExercisesForWorkout(workoutId: Long): List<PlannedExercise> =
        withContext(Dispatchers.IO) {
            workoutDao.getExercisesForWorkoutDirect(workoutId)
        }


    suspend fun getAnyWorkoutForDate(date: LocalDate): PlannedWorkout? =
        withContext(Dispatchers.IO) {
            workoutDao.getAnyWorkoutForDate(date)
        }

    // ═══════════════════════════════════════════════════════════
    // MUTATIONER (Transactions)
    // ═══════════════════════════════════════════════════════════

    @Transaction
    suspend fun createSessionFromTemplate(templateDayId: Long, date: LocalDate): Long {
        return withContext(Dispatchers.IO) {
            val dayWithSlots = programDao.getWorkoutDayWithSlotsSync(templateDayId)
            val slots = dayWithSlots.slots

            val lastWorkout = workoutDao.getLastCompletedWorkoutByDayId(templateDayId)

            val newWorkoutId = workoutDao.insertPlannedWorkout(
                PlannedWorkout(
                    scheduledDate = date,
                    programId = dayWithSlots.day.programId,
                    dayId = templateDayId,
                    dayType = dayWithSlots.day.name,
                    isCompleted = false
                )
            )

            slots.forEach { slot ->
                val peId = workoutDao.insertExercise(
                    PlannedExercise(
                        workoutId = newWorkoutId,
                        exerciseId = slot.exerciseId,
                        order = slot.orderIndex,
                        targetSets = slot.targetSets,
                        targetReps = slot.targetReps,
                        targetRpe = slot.targetRpe,
                        targetWeight = slot.targetWeight,
                        notes = slot.notes ?: ""
                    )
                )

                val historySets = if (lastWorkout != null) {
                    workoutDao.getSetsByWorkoutAndExercise(lastWorkout.id, slot.exerciseId)
                } else emptyList()

                val setsToInsert = mutableListOf<SetInput>()

                for (i in 1..slot.targetSets) {
                    val historySet = historySets.getOrNull(i - 1)
                    val finalWeight = historySet?.weight ?: slot.targetWeight ?: 0.0
                    val finalReps = historySet?.reps ?: slot.targetReps
                    val finalRpe = historySet?.rpe ?: slot.targetRpe

                    val metrics = SetMetricsCalculator.calculate(finalWeight, finalReps)

                    setsToInsert.add(
                        SetInput(
                            plannedExerciseId = peId,
                            setNumber = i,
                            weight = finalWeight,
                            reps = finalReps,
                            volume = metrics.volume,
                            estimated1RM = metrics.estimated1RM,
                            rpe = finalRpe,
                            isCompleted = false
                        )
                    )
                }
                workoutDao.insertSets(setsToInsert)
            }
            newWorkoutId
        }
    }

    /**
     * NY: Atomisk tilføjelse af sæt med korrekt nummerering
     */
    suspend fun addSetToExercise(plannedExerciseId: Long) {
        withContext(Dispatchers.IO) {
            // Hent nuværende sæt for at finde max nummer
            val currentSets = workoutDao.getSetsForExerciseFlow(plannedExerciseId).first()
            val maxNumber = currentSets.maxOfOrNull { it.setNumber } ?: 0
            val lastSet = currentSets.maxByOrNull { it.setNumber }

            val newSet = SetInput(
                plannedExerciseId = plannedExerciseId,
                setNumber = maxNumber + 1,
                weight = lastSet?.weight ?: 0.0,
                reps = lastSet?.reps ?: 0,
                rpe = lastSet?.rpe,
                volume = 0.0,
                estimated1RM = 0.0,
                isCompleted = false
            )
            workoutDao.insertSets(listOf(newSet))
        }
    }

    suspend fun updateWorkout(workout: PlannedWorkout) =
        withContext(Dispatchers.IO) { workoutDao.updateWorkout(workout) }




    suspend fun getPersonalRecordForExercise(exerciseId: Long): Double? =
        withContext(Dispatchers.IO) {
            workoutDao.getPersonalRecordsForExercises(listOf(exerciseId))
                .firstOrNull()?.personalRecord
        }

    suspend fun getSessionCountForExercise(exerciseId: Long): Int =
        withContext(Dispatchers.IO) {
            workoutDao.getSessionCountForExercise(exerciseId)
        }

    suspend fun getSessionMaxE1RM(workoutId: Long, exerciseId: Long): Double? =
        withContext(Dispatchers.IO) {
            workoutDao.getSessionMaxE1RM(workoutId, exerciseId)
        }

    suspend fun getRecentCompletedWorkouts(limit: Int): List<PlannedWorkout> =
        withContext(Dispatchers.IO) {
            workoutDao.getRecentCompletedWorkouts(limit)
        }

    suspend fun getCurrentSetsForExercises(plannedExerciseIds: List<Long>): Map<Long, List<SetInput>> =
        withContext(Dispatchers.IO) {
            workoutDao.getSetsForPlannedExercises(plannedExerciseIds).groupBy { it.plannedExerciseId }
        }
}