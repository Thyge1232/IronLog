package com.example.mymenuapp.data.repository

import androidx.room.Transaction
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SetMetricsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton





@Singleton
class LoggingRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val programDao: ProgramDao,
    private val exerciseDao: ExerciseDao,
    @Named("ironlog_json") private val jsonParser: Json  // ← tilføj

) {
    // ═══════════════════════════════════════════════════════════
    // FLOW-BASEREDE QUERIES (Real-time UI updates)
    // ═══════════════════════════════════════════════════════════
    @Transaction
    suspend fun migrateLegacyBackoffs() {
        val exercises = workoutDao.getExercisesNeedingMigration()
        if (exercises.isEmpty()) return

        val templates = exerciseDao
            .getExercisesByIds(exercises.map { it.exerciseId }.distinct())
            .associateBy { it.id }

        exercises.forEach { ex ->
            val strategy = ProgressionStrategy.RpeAuto(
                targetReps = ex.targetReps,
                targetRpe = ex.targetRpe ?: 8f,
                backoffPercentage = ex.backoffPercentage ?: 0.8f,
                backoffSetCount = ex.backoffSetCount ?: 2,
                smallestIncrementKg = templates[ex.exerciseId]?.preferredIncrementKg ?: 2.5f
            )
            val json = jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
            workoutDao.updateProgressionStrategyJson(ex.id, json)
        }
    }

    suspend fun copyFullWorkout(sourceDate: LocalDate, targetDate: LocalDate): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceWorkout = workoutDao.getWorkoutByDate(sourceDate)
                    ?: throw IllegalStateException("No source workout for $sourceDate")
                val sourceExercises = workoutDao.getExercisesWithSetsFlow(sourceWorkout.id).first()
                val targetWorkoutId = createBlankSession(targetDate)

                val preparedExercises = sourceExercises.map { relation ->
                    val preparedSets = relation.sets.map { set ->
                        val metrics = SetMetricsCalculator.calculate(set.weight, set.reps)
                        set.copy(id = 0L, isCompleted = false,
                            volume = metrics.volume, estimated1RM = metrics.estimated1RM)
                    }
                    relation.copy(sets = preparedSets)
                }

                workoutDao.copyWorkoutTransaction(
                    sourceWorkoutId = sourceWorkout.id,
                    targetWorkoutId = targetWorkoutId,
                    exercises = preparedExercises
                )
                targetWorkoutId
            }
        }

    // I LoggingRepository
        suspend fun deleteExercise(plannedExerciseId: Long) {
        withContext(Dispatchers.IO) {
            workoutDao.softDeleteExercise(plannedExerciseId)
        }
    }
    suspend fun restoreExercise(plannedExerciseId: Long) {
        withContext(Dispatchers.IO) {
            workoutDao.restoreDeletedExercise(plannedExerciseId)
        }
    }


    // ═══════════════════════════════════════════════════════════
    // SYNC QUERIES (One-shot loading med IO dispatcher)
    // ═══════════════════════════════════════════════════════════

    suspend fun getWorkoutByDate(date: LocalDate): PlannedWorkout? =
        withContext(Dispatchers.IO) { workoutDao.getWorkoutByDate(date) }

    suspend fun getExercisesWithSetsSync(workoutId: Long): List<PlannedExerciseWithSets> =
        withContext(Dispatchers.IO) { workoutDao.getExercisesWithSetsFlow(workoutId).first() }

    suspend fun getExercisesForWorkout(workoutId: Long): List<PlannedExercise> =
        withContext(Dispatchers.IO) { workoutDao.getExercisesForWorkoutDirect(workoutId) }

    suspend fun getSetsForMultipleExercises(exerciseIds: List<Long>): List<SetInput> =
        withContext(Dispatchers.IO) {
            if (exerciseIds.isEmpty()) emptyList()
            else workoutDao.getSetsForMultipleExercises(exerciseIds)
        }


    // ═══════════════════════════════════════════════════════════
    // WORKOUT CREATION (Fra program template)
    // ═══════════════════════════════════════════════════════════
    // I din LoggingRepository klasse
    suspend fun swapExercise(plannedExerciseId: Long, newExerciseId: Long) {
        withContext(Dispatchers.IO) {
            workoutDao.updateExerciseTemplate(plannedExerciseId, newExerciseId)
        }
    }
    suspend fun clearProgressionStrategy(plannedExerciseId: Long) {
        withContext(Dispatchers.IO) {
            workoutDao.clearProgressionStrategy(plannedExerciseId)
        }
    }

    suspend fun updateNextSessionTargets(exerciseId: Long, weight: Double, reps: Int, rpe: Float, failures: Int) {
        withContext(Dispatchers.IO) {
            workoutDao.updateNextSessionTargets(exerciseId, weight, reps, rpe, failures)
        }
    }
    suspend fun createSessionFromTemplate(
        templateDayId: Long,
        date: LocalDate,
        forceOverwrite: Boolean = false
    ): CreateSessionResult {
        return withContext(Dispatchers.IO) {
            val existingWorkout = workoutDao.getWorkoutByDate(date)

            if (existingWorkout != null) {
                if (!forceOverwrite) {
                    return@withContext CreateSessionResult.Conflict(existingWorkout.id)
                }
                workoutDao.deleteExercisesByWorkoutId(existingWorkout.id)
                workoutDao.deleteWorkoutById(existingWorkout.id)
            }

            // Opret ny workout og udfyld som før
            val dayWithSlots = programDao.getWorkoutDayWithSlotsSync(templateDayId)
            val slots = dayWithSlots.slots

            val workoutId = workoutDao.insertPlannedWorkout(
                PlannedWorkout(
                    scheduledDate = date,
                    programId = dayWithSlots.day.programId,
                    dayId = templateDayId,
                    dayType = dayWithSlots.day.name,
                    isCompleted = false
                )
            )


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
                        // ===== ONLY COPY progressionStrategyJson =====
                        progressionStrategyJson = slot.progressionStrategyJson
                        // Do NOT copy backoffPercentage / backoffSetCount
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

            CreateSessionResult.Success(workoutId)
        }
    }

    // ═══════════════════════════════════════════════════════════
    // MUTATIONS - Logning af træning
    // ═══════════════════════════════════════════════════════════

    suspend fun updateSetAtomically(
        setId: Long,
        weight: Double,
        reps: Int,
        rpe: Float?
    ) {
        withContext(Dispatchers.IO) {
            val metrics = SetMetricsCalculator.calculate(weight, reps)
            workoutDao.updateSetComplete(
                id = setId,
                weight = weight,
                reps = reps,
                rpe = rpe,
                volume = metrics.volume,
                estimated1RM = metrics.estimated1RM,
                now = System.currentTimeMillis()
            )
        }
    }



    suspend fun updateExerciseOrders(updates: List<ExerciseOrderUpdate>) {
        withContext(Dispatchers.IO) {
            workoutDao.updateAllExerciseOrders(updates)
        }
    }

    suspend fun deleteSet(setId: Long) {
        withContext(Dispatchers.IO) {
            workoutDao.deleteSetAndRenumber(setId)
        }
    }

    suspend fun addSetToExerciseAndReturnId(plannedExerciseId: Long, templateSet: SetInput): Long {
        return withContext(Dispatchers.IO) {
            // Sørg for at ID er 0 så Room autogenererer
            val setToInsert = templateSet.copy(id = 0L)
            val insertedIds = workoutDao.insertSets(listOf(setToInsert))
            insertedIds.first()
        }
    }
    suspend fun markWorkoutCompleteWithSurvey(
        workoutId: Long,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Int?
    ) = withContext(Dispatchers.IO) {
        workoutDao.markWorkoutCompleteWithSurvey(workoutId, sleep, stress, fatigueRating)
    }



    suspend fun updateSetCompleted(setId: Long, completed: Boolean) {
        withContext(Dispatchers.IO) {
            workoutDao.updateCompleted(setId, completed, System.currentTimeMillis())
        }
    }

    // ═══════════════════════════════════════════════════════════
    // NAVIGATION - Find næste dag i program rotation
    // ═══════════════════════════════════════════════════════════

    suspend fun getNextScheduledDayId(): Long? = withContext(Dispatchers.IO) {
        val activeProgram = programDao.getActiveProgram() ?: return@withContext null
        val days = programDao.getDaysForProgramSync(activeProgram.id)
        if (days.isEmpty()) return@withContext null

        val lastCompleted = workoutDao.getLastCompletedWorkoutForProgram(activeProgram.id)

        return@withContext if (lastCompleted == null) {
            days.first().id
        } else {
            val lastDayIndex = days.indexOfFirst { it.id == lastCompleted.dayId }
            val nextIndex = if (lastDayIndex == -1 || lastDayIndex == days.lastIndex) 0
            else lastDayIndex + 1
            days[nextIndex].id
        }
    }

    // ═══════════════════════════════════════════════════════════
    // ANALYTICS & HISTORIK
    // ═══════════════════════════════════════════════════════════

    suspend fun getExercisesHistory(exerciseIds: List<Long>): Map<Long, List<SetInput>> {
        return withContext(Dispatchers.IO) {
            workoutDao.getHistoryForExercises(exerciseIds).groupBy(
                keySelector = { it.exerciseTemplateId },
                valueTransform = { it.setInput }
            )
        }
    }

    suspend fun getPersonalRecordsForExercises(exerciseIds: List<Long>): Map<Long, Double> =
        withContext(Dispatchers.IO) {
            workoutDao.getPersonalRecordsForExercises(exerciseIds)
                .associate { it.exerciseId to it.personalRecord }
        }

    suspend fun createBlankSession(date: LocalDate): Long {
        return withContext(Dispatchers.IO) {
            val existing = workoutDao.getWorkoutByDate(date)
            if (existing != null) {
                // Workout findes allerede – brug dens ID
                existing.id
            } else {
                // Opret en ny tom workout
                val newWorkout = PlannedWorkout(
                    scheduledDate = date,
                    programId = 0,        // Sæt evt. via aktivt program
                    dayId = 0,
                    dayType = null,
                    isCompleted = false
                )
                workoutDao.insertPlannedWorkout(newWorkout)
            }
        }
    }
    suspend fun insertExerciseAndSets(exercise: PlannedExercise, sets: List<SetInput>) {
        withContext(Dispatchers.IO) {
            val newExerciseId = workoutDao.insertExercise(exercise)
            workoutDao.insertSets(sets.map { it.copy(plannedExerciseId = newExerciseId) })
        }
    }

    sealed class CreateSessionResult {
        data class Success(val workoutId: Long) : CreateSessionResult()
        data class Conflict(val existingWorkoutId: Long) : CreateSessionResult()
    }

}

