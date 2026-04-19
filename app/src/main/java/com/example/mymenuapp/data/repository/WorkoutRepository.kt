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

            // ✅ Håndter eksisterende workout – overskriv den, så vi undgår dubletter
            val existingWorkout = workoutDao.getWorkoutByDate(date)
            val workoutId = if (existingWorkout != null) {
                workoutDao.deleteExercisesByWorkoutId(existingWorkout.id)
                existingWorkout.id
            } else {
                workoutDao.insertPlannedWorkout(
                    PlannedWorkout(
                        scheduledDate = date,
                        programId = dayWithSlots.day.programId,
                        dayId = templateDayId,
                        dayType = dayWithSlots.day.name,
                        isCompleted = false
                    )
                )
            }

            val lastWorkout = workoutDao.getLastCompletedWorkoutByDayId(templateDayId)

            slots.forEach { slot ->
                val peId = workoutDao.insertExercise(
                    PlannedExercise(
                        workoutId = workoutId,
                        exerciseId = slot.exerciseId,
                        order = slot.orderIndex,
                        targetSets = slot.targetSets,
                        targetReps = slot.targetReps,
                        targetRpe = slot.targetRpe,
                        targetWeight = slot.targetWeight,
                        notes = slot.notes ?: "",
                        progressionStrategyJson = slot.progressionStrategyJson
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

            workoutId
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


    suspend fun getCurrentSetsForExercises(plannedExerciseIds: List<Long>): Map<Long, List<SetInput>> =
        withContext(Dispatchers.IO) {
            workoutDao.getSetsForPlannedExercises(plannedExerciseIds).groupBy { it.plannedExerciseId }
        }
}