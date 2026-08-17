package com.example.mymenuapp.data.repository

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SetMetricsCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton


@Singleton
class LoggingRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val programDao: ProgramDao,
    private val exerciseDao: ExerciseDao,
    private val db: AppDatabase,

    @Named("ironlog_json") private val jsonParser: Json,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,

) {
    suspend fun getPreviousNotesForExercise(
        templateExerciseId: Long,
        date: LocalDate
    ): List<Pair<String, String>> = withContext(ioDispatcher) {
        val formatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)
        workoutDao.getPreviousNotesForExercise(templateExerciseId, date).map { tuple ->
            tuple.date.format(formatter) to tuple.notes
        }
    }


    suspend fun restoreSet(set: SetInput): Long = withContext(ioDispatcher) {
        workoutDao.insertSetAndRenumber(set)
    }

    suspend fun updateSetNumber(setId: Long, setNumber: Int) = withContext(ioDispatcher) {
        workoutDao.updateSetNumber(setId, setNumber)
    }

    suspend fun migrateLegacyBackoffs() {
        withContext(ioDispatcher) {
            db.withTransaction {
                val exercises = workoutDao.getExercisesNeedingMigration()
                if (exercises.isEmpty()) return@withTransaction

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
        }
    }

    suspend fun updateExerciseNotes(plannedExerciseId: Long, notes: String?) {
        withContext(ioDispatcher) {
            workoutDao.updateExerciseNotes(plannedExerciseId, notes)
        }
    }

    suspend fun swapExerciseInWorkout(
        plannedExerciseId: Long,
        newExerciseId: Long,
        targetSets: Int = 3,
        targetReps: Int = 8,
        targetRpe: Float = 8.0f
    ): List<Long> = withContext(ioDispatcher) {
        db.withTransaction {
            val currentEx = workoutDao.getPlannedExerciseById(plannedExerciseId)
                ?: return@withTransaction emptyList()

            workoutDao.deleteSetsByPlannedExercise(plannedExerciseId)

            val updatedEx = currentEx.copy(
                exerciseId = newExerciseId,
                targetSets = targetSets,
                targetReps = targetReps,
                targetRpe = targetRpe,
                // exerciseId now points at a different lift, so the old prescription is a weight
                // for another exercise. Left behind, the numpad offered it: baseValue filters the
                // rebuilt 0.0 sets away and falls through to targetWeight.
                targetWeight = null,
                nextSessionTargetWeight = null,
                nextSessionTargetReps = null,
                nextSessionTargetRpe = null,
                consecutiveFailures = 0,
                progressionStrategyJson = null
            )
            workoutDao.updatePlannedExercise(updatedEx)

            val newSets = (1..targetSets).map { i ->
                SetInput(
                    plannedExerciseId = plannedExerciseId,
                    setNumber = i,
                    weight = 0.0,
                    reps = targetReps,
                    rpe = targetRpe,
                    volume = 0.0,
                    estimated1RM = 0.0,
                    isCompleted = false,
                    isAutoGenerated = false
                )
            }
            workoutDao.insertSets(newSets)
        }
    }


    // forceOverwrite guard; exceptions propagate (VM catches).
    suspend fun copyFullWorkout(
        sourceDate: LocalDate,
        targetDate: LocalDate,
        forceOverwrite: Boolean = false
    ): CopyWorkoutResult = withContext(ioDispatcher) {
        db.withTransaction {
            val sourceWorkout = workoutDao.getWorkoutByDate(sourceDate)
                ?: throw IllegalStateException("No source workout for $sourceDate")
            val sourceExercises = workoutDao.getExercisesWithSetsDirect(sourceWorkout.id)

            val existing = workoutDao.getWorkoutByDate(targetDate)
            if (existing != null && !forceOverwrite) {
                return@withTransaction CopyWorkoutResult.Conflict(existing.id)
            }
            existing?.let { workoutDao.deleteWorkoutCascade(it.id) }
            val targetWorkoutId = workoutDao.insertPlannedWorkout(
                        PlannedWorkout(
                            scheduledDate = targetDate,
                            programId = sourceWorkout.programId,
                            dayId = sourceWorkout.dayId,
                            dayType = sourceWorkout.dayType,
                            isCompleted = false
                        )
                    )

                    val preparedExercises = sourceExercises.map { relation ->
                        val ex = relation.exercise

                        // 1. Parse progression strategy
                        val strategy = ex.progressionStrategyJson?.takeIf { it.isNotBlank() }?.let { json ->
                            runCatching { jsonParser.decodeFromString<ProgressionStrategy>(json) }.getOrNull()
                        }

                        // Discriminator: Er det en backoff-øvelse eller straight-set?
                        val hasBackoffStrategy = ProgressionEngine.producesBackoffs(strategy)

                        val targetWeight = ex.nextSessionTargetWeight?.takeIf { it > 0.0 }
                        val targetReps = ex.nextSessionTargetReps?.takeIf { it > 0 } ?: ex.targetReps
                        val targetRpe = ex.nextSessionTargetRpe?.takeIf { it > 0.0f } ?: ex.targetRpe

                        val manualSets = relation.sets.filter { !it.isAutoGenerated }.sortedBy { it.setNumber }
                        val historicalTopSet = manualSets.firstOrNull()



// Reps/RPE = the plan (nextSessionTarget* or the session's own target),
// NEVER the last logged set's actual values — a failed 5-rep set must not
// become the copy's plan. (baseReps' history-fallback was already dead code:
// targetReps is non-null Int. baseRpe's was live: targetRpe is Float? and
// leaked historicalTopSet.rpe when both nextSessionTargetRpe and ex.targetRpe
// were null.) Weight stays progressive off the top set.
                        val baseWeight = targetWeight ?: historicalTopSet?.weight ?: 0.0
                        val baseReps = targetReps
                        val baseRpe = targetRpe

                        val preparedSets = if (hasBackoffStrategy) {
                            val topSet = manualSets.firstOrNull()
                            if (topSet != null) {
                                val metrics = SetMetricsCalculator.calculate(baseWeight, baseReps, baseRpe)
                                listOf(
                                    topSet.copy(
                                        id = 0L,
                                        setNumber = 1,
                                        weight = baseWeight,
                                        reps = baseReps,
                                        rpe = baseRpe,
                                        volume = metrics.volume,
                                        estimated1RM = metrics.estimated1RM,
                                        isCompleted = false,
                                        isAutoGenerated = false
                                    )
                                )
                            } else {
                                val metrics = SetMetricsCalculator.calculate(baseWeight, baseReps, baseRpe)
                                listOf(
                                    SetInput(
                                        id = 0L, plannedExerciseId = 0L, setNumber = 1,
                                        weight = baseWeight, reps = baseReps, rpe = baseRpe,
                                        volume = metrics.volume, estimated1RM = metrics.estimated1RM,
                                        isCompleted = false, isAutoGenerated = false
                                    )
                                )
                            }
                        } else if (strategy != null) {
                            if (manualSets.isNotEmpty()) {
                                manualSets.mapIndexed { index, set ->
                                    val metrics = SetMetricsCalculator.calculate(baseWeight, baseReps, baseRpe)
                                    set.copy(
                                        id = 0L,
                                        setNumber = index + 1,
                                        weight = baseWeight,
                                        reps = baseReps,
                                        rpe = baseRpe,
                                        volume = metrics.volume,
                                        estimated1RM = metrics.estimated1RM,
                                        isCompleted = false,
                                        isAutoGenerated = false
                                    )
                                }
                            } else {
                                val metrics = SetMetricsCalculator.calculate(baseWeight, baseReps, baseRpe)
                                (1..3).map { i ->
                                    SetInput(
                                        id = 0L, plannedExerciseId = 0L, setNumber = i,
                                        weight = baseWeight, reps = baseReps, rpe = baseRpe,
                                        volume = metrics.volume, estimated1RM = metrics.estimated1RM,
                                        isCompleted = false, isAutoGenerated = false
                                    )
                                }
                            }
                        } else {
                            if (manualSets.isNotEmpty()) {
                                manualSets.mapIndexed { index, set ->
                                    set.copy(
                                        id = 0L,
                                        setNumber = index + 1,
                                        isCompleted = false,
                                        isAutoGenerated = false
                                    )
                                }
                            } else {
                                // ✅ FIX: Brug baseWeight (ikke hardcoded 0.0) for konsistens
                                val metrics = SetMetricsCalculator.calculate(baseWeight, baseReps, baseRpe)
                                (1..3).map { i ->
                                    SetInput(
                                        id = 0L, plannedExerciseId = 0L, setNumber = i,
                                        weight = baseWeight, reps = baseReps, rpe = baseRpe,
                                        volume = metrics.volume, estimated1RM = metrics.estimated1RM,
                                        isCompleted = false, isAutoGenerated = false
                                    )
                                }
                            }
                        }

                        relation.copy(
                            exercise = ex.copy(
                                id = 0L,
                                workoutId = targetWorkoutId,
                                // Same rule as the import: the anchor is the weight the sets were
                                // prefilled with. Carrying the source's targetWeight over — while
                                // its progression fed the sets — judged the copy against a number
                                // that belonged to another session and appeared nowhere on screen.
                                // Read off preparedSets rather than baseWeight: the no-strategy
                                // branch copies the logged sets verbatim and never applies it.
                                targetWeight = preparedSets.firstOrNull()?.weight?.takeIf { it > 0.0 },
                                nextSessionTargetWeight = null,
                                nextSessionTargetReps = null,
                                nextSessionTargetRpe = null,
                                consecutiveFailures = 0,
                                progressionPreset = ex.progressionPreset
                            ),
                            sets = preparedSets
                        )
                    }

            workoutDao.copyWorkoutTransaction(
                sourceWorkoutId = sourceWorkout.id,
                targetWorkoutId = targetWorkoutId,
                exercises = preparedExercises
            )
            CopyWorkoutResult.Success(targetWorkoutId)
        }
    }



    suspend fun deleteExercise(plannedExerciseId: Long) {
        withContext(ioDispatcher) {
            workoutDao.softDeleteExercise(plannedExerciseId)
        }
    }

    suspend fun restoreExercise(plannedExerciseId: Long) {
        withContext(ioDispatcher) {
            workoutDao.restoreDeletedExercise(plannedExerciseId)
        }
    }


    // ═══════════════════════════════════════════════════════════
    // SYNC QUERIES (One-shot loading med IO dispatcher)
    // ═══════════════════════════════════════════════════════════

    suspend fun getWorkoutByDate(date: LocalDate): PlannedWorkout? =
        withContext(ioDispatcher) { workoutDao.getWorkoutByDate(date) }

    suspend fun getExercisesWithSetsSync(workoutId: Long): List<PlannedExerciseWithSets> =
        withContext(ioDispatcher) {
            workoutDao.getExercisesWithSetsDirect(workoutId)
        }

    suspend fun createSessionFromScratch(
        date: LocalDate,
        batch: List<Pair<PlannedExercise, List<SetInput>>>
    ): Long = withContext(ioDispatcher) {
        db.withTransaction {
            val workoutId = workoutDao.getWorkoutByDate(date)?.id
                ?: workoutDao.insertPlannedWorkout(
                    PlannedWorkout(
                        scheduledDate = date,
                        programId = 0,
                        dayId = 0,
                        dayType = null,
                        isCompleted = false
                    )
                )
            val batchWithWorkoutId =
                batch.map { (ex, sets) -> ex.copy(workoutId = workoutId) to sets }
            insertExerciseBatch(batchWithWorkoutId)
            workoutId
        }
    }

    suspend fun createSessionFromTemplate(
        templateDayId: Long,
        date: LocalDate,
        forceOverwrite: Boolean = false,
        /** The active block week's volume multiplier; 1.0 when no program is periodised. */
        volumeMultiplier: Float = 1.0f
    ): CreateSessionResult {
        return withContext(ioDispatcher) {
            val dayWithSlots = programDao.getWorkoutDayWithSlotsSync(templateDayId)
            val slots = dayWithSlots.slots.sortedBy { it.orderIndex }

            val lastWorkout = workoutDao.getLastCompletedWorkoutByDayId(templateDayId)
            val lastExercises = lastWorkout?.let {
                workoutDao.getExercisesForWorkoutDirect(it.id)
            } ?: emptyList()

            val parsedStrategies: Map<String, ProgressionStrategy?> = slots
                .mapNotNull { it.progressionStrategyJson?.takeIf { j -> j.isNotBlank() } }
                .distinct()
                .associateWith { json ->
                    runCatching { jsonParser.decodeFromString<ProgressionStrategy>(json) }.getOrNull()
                }

            db.withTransaction {
                val existingWorkout = workoutDao.getWorkoutByDate(date)
                if (existingWorkout != null) {
                    if (!forceOverwrite) return@withTransaction CreateSessionResult.Conflict(
                        existingWorkout.id
                    )
                    workoutDao.deleteExercisesByWorkoutId(existingWorkout.id)
                    workoutDao.deleteWorkoutById(existingWorkout.id)
                }

                val workoutId = workoutDao.insertPlannedWorkout(
                    PlannedWorkout(
                        scheduledDate = date,
                        programId = dayWithSlots.day.programId,
                        dayId = templateDayId,
                        dayType = dayWithSlots.day.name,
                        isCompleted = false
                    )
                )

                val exerciseOccurrenceCounters = mutableMapOf<Long, Int>()
                val slotMatchedExercises: List<PlannedExercise?> = slots.map { slot ->
                    val idx = exerciseOccurrenceCounters.getOrDefault(slot.exerciseId, 0)
                    exerciseOccurrenceCounters[slot.exerciseId] = idx + 1
                    lastExercises
                        .filter { it.exerciseId == slot.exerciseId }
                        .sortedBy { it.id }
                        .getOrNull(idx)
                }

                slots.forEachIndexed { slotIdx, slot ->
                    val matchedLastExercise = slotMatchedExercises[slotIdx]
                    val historySets = matchedLastExercise?.let {
                        workoutDao.getSetsForExerciseDirect(it.id)
                    } ?: emptyList()

                    val progressionWeight = matchedLastExercise
                        ?.nextSessionTargetWeight
                        ?.takeIf { it > 0.0 }

                    val strategy = slot.progressionStrategyJson?.let { parsedStrategies[it] }

                    val hasBackoffs = ProgressionEngine.producesBackoffs(strategy)
                    val preset = slot.progressionPreset
                        ?.let { runCatching { ProgressionPreset.valueOf(it) }.getOrNull() }

                    val setsToGenerate = when {
                        // One top set; the back-offs are appended below.
                        hasBackoffs -> 1
                        // A main lift in a week whose block config carries no back-offs. The block
                        // has already had its say by zeroing them, so the multiplier stays out.
                        ProgressionEngine.isMainLift(preset, strategy) -> slot.targetSets
                        else -> ProgressionEngine.scaleAccessorySets(slot.targetSets, volumeMultiplier)
                    }

                    val topHistorySet = historySets.firstOrNull()
                    // The Kg cell is the lifter's instruction and outranks the carried-forward
                    // target: typing 105 in the builder must mean 105, not "105 unless the app
                    // already decided otherwise". Auto-sync rewrites the cell at every finish, so
                    // a cell that differs from the last computed target is one the lifter edited.
                    // Gating this on the auto-sync toggle was rejected — a hidden switch deciding
                    // which number governs is the bug this whole change exists to remove.
                    val baseWeight = slot.targetWeight?.takeIf { it > 0.0 }
                        ?: progressionWeight
                        ?: topHistorySet?.weight?.takeIf { it > 0.0 }
                        ?: 0.0

                    // The anchor is what the sets were prefilled with, never the Kg cell directly:
                    // judging a session against a number the screen never shows made a HOLD read as
                    // the app raising the weight. The cell still seeds a history-less exercise, via
                    // baseWeight's own fallback. 0.0 stays null — "unknown" blocks nothing.
                    val peId = workoutDao.insertExercise(
                        PlannedExercise(
                            workoutId = workoutId,
                            exerciseId = slot.exerciseId,
                            order = slot.orderIndex,
                            targetSets = slot.targetSets,
                            targetReps = slot.targetReps,
                            targetRpe = slot.targetRpe,
                            targetWeight = baseWeight.takeIf { it > 0.0 },
                            notes = slot.notes ?: "",
                            progressionStrategyJson = slot.progressionStrategyJson,
                            progressionPreset = slot.progressionPreset
                        )
                    )

                    val progressionReps = slot.targetReps
                    val progressionRpe = slot.targetRpe

                    val setsToInsert = mutableListOf<SetInput>()
                    for (i in 1..setsToGenerate) {
                        // One target per exercise, repeated on every set: a program asks for
                        // e.g. 3×8, not 3×(whatever you happened to hit last time).
                        val finalWeight = baseWeight
                        val finalReps = progressionReps
                        val finalRpe = progressionRpe
                        val metrics = SetMetricsCalculator.calculate(finalWeight, finalReps)
                        setsToInsert.add(
                            SetInput(
                                plannedExerciseId = peId,
                                setNumber = i,
                                weight = finalWeight,
                                reps = finalReps,
                                rpe = finalRpe,
                                volume = metrics.volume,
                                estimated1RM = metrics.estimated1RM,
                                isCompleted = false,
                                isAutoGenerated = false
                            )
                        )
                    }
                    workoutDao.insertSets(setsToInsert)
                }

                CreateSessionResult.Success(workoutId)
            }
        }
    }

    suspend fun deleteWorkoutCascade(workoutId: Long) {
        withContext(ioDispatcher) {
            workoutDao.deleteWorkoutCascade(workoutId)
        }
    }


    // ═══════════════════════════════════════════════════════════
    // MUTATIONS - Logning af træning
    // ═══════════════════════════════════════════════════════════

    suspend fun updateSetAtomically(setId: Long, weight: Double, reps: Int, rpe: Float?) {
        withContext(ioDispatcher) {
            val metrics = SetMetricsCalculator.calculate(weight, reps, rpe)
            workoutDao.updateSetMetrics(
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

    suspend fun getRecentCompletedSessions(limit: Int = 15): List<PlannedWorkout> =
        withContext(ioDispatcher) {
            workoutDao.getRecentCompletedWorkouts(limit)
        }


    suspend fun updateExerciseOrders(updates: List<ExerciseOrderUpdate>) {
        withContext(ioDispatcher) {
            workoutDao.updateAllExerciseOrders(updates)
        }
    }

    suspend fun deleteSet(setId: Long) {
        withContext(ioDispatcher) {
            workoutDao.deleteSetAndRenumber(setId)
        }
    }

    suspend fun addSetToExerciseAndReturnId(plannedExerciseId: Long, templateSet: SetInput): Long {
        return withContext(ioDispatcher) {
            // Sørg for at ID er 0 så Room autogenererer
            val setToInsert = templateSet.copy(id = 0L)
            val insertedIds = workoutDao.insertSets(listOf(setToInsert))
            insertedIds.first()
        }
    }



    suspend fun updateSetCompleted(setId: Long, completed: Boolean) {
        withContext(ioDispatcher) {
            workoutDao.updateCompleted(setId, completed, System.currentTimeMillis())
        }
    }

    // ═══════════════════════════════════════════════════════════
    // NAVIGATION - Find næste dag i program rotation
    // ═══════════════════════════════════════════════════════════

    suspend fun getNextScheduledDayId(): Long? = withContext(ioDispatcher) {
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

    // Tilføj denne data class øverst i filen (eller som inner class)


    // Tilføj denne metode i LoggingRepository
    suspend fun insertExerciseBatch(
        items: List<Pair<PlannedExercise, List<SetInput>>>
    ): List<InsertExerciseResult> = withContext(ioDispatcher) {
        db.withTransaction {
            items.map { (exercise, sets) ->
                val exId = workoutDao.insertExercise(exercise)
                val setsWithExId = sets.map { it.copy(plannedExerciseId = exId) }
                val setIds = workoutDao.insertSets(setsWithExId)
                val setIdMap = sets.mapIndexed { idx, s -> s.setNumber to setIds[idx] }.toMap()
                InsertExerciseResult(exId, setIdMap)
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // ANALYTICS & HISTORIK
    // ═══════════════════════════════════════════════════════════

    suspend fun getExercisesHistory(exerciseIds: List<Long>, currentDate: LocalDate): Map<Long, List<SetInput>> {
        return withContext(ioDispatcher) {
            if (exerciseIds.isEmpty()) return@withContext emptyMap()
            workoutDao.getHistoryForExercises(exerciseIds, currentDate).groupBy(
                keySelector = { it.exerciseTemplateId },
                valueTransform = { it.setInput }
            )
        }
    }

    /**
     * Best e1RM per exercise BEFORE [excludeWorkoutId] — the bar a set logged today has to clear
     * to be a PR. Passing the session's own workout id is required, not optional: without it the
     * record already contains today's sets and nothing can ever beat it.
     */
    suspend fun getPersonalRecordsForExercises(
        exerciseIds: List<Long>,
        excludeWorkoutId: Long
    ): Map<Long, Double> =
        withContext(ioDispatcher) {
            workoutDao.getPersonalRecordsForExercises(exerciseIds, excludeWorkoutId)
                .associate { it.exerciseId to it.personalRecord }
        }

    suspend fun createBlankSession(date: LocalDate): Long {
        return withContext(ioDispatcher) {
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


    // 🛠 FIX BUG 3: Data class til at holde batch-updates i hukommelsen
    data class TargetUpdate(
        val plannedExerciseId: Long,
        val weight: Double,
        val reps: Int,
        val rpe: Float,
        val failures: Int
    )

    // ✅ NY DTO: Transporterer færdigberegne slot-opdateringer fra ViewModel
    data class SlotUpdate(
        val slotId: Long,
        val targetWeight: Double?
    )

    suspend fun completeWorkoutAndProgressTargets(
        workoutId: Long,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Float?,
        bodyweightKg: Double? = null,
        targetUpdates: List<TargetUpdate>,
        slotUpdates: List<SlotUpdate> = emptyList(),
        // Pakke B snapshot fields (nullable -> unknown for callers that lack them)
        durationMinutes: Long? = null,
        blockType: String? = null,
        weekInBlock: Int? = null,
        sessionStartedAt: Long? = null
    ) = withContext(ioDispatcher) {
        db.withTransaction {
            workoutDao.markWorkoutCompleteWithSurvey(
                workoutId, sleep, stress, fatigueRating, bodyweightKg,
                durationMinutes, blockType, weekInBlock, sessionStartedAt
            )

            // 1. Opdatér planned_exercises (eksisterende logik)
            if (targetUpdates.isNotEmpty()) {
                targetUpdates.forEach { update ->
                    workoutDao.updateNextSessionTargets(
                        plannedExerciseId = update.plannedExerciseId,
                        weight = update.weight,
                        reps = update.reps,
                        rpe = update.rpe,
                        failures = update.failures
                    )
                }
            }

            // ✅ 2. Opdatér exercise_slots via direkte SQL (NY auto-sync logik)
            if (slotUpdates.isNotEmpty()) {
                slotUpdates.forEach { slotUpdate ->
                    programDao.updateSlotWeightDirect(
                        slotId = slotUpdate.slotId,
                        weight = slotUpdate.targetWeight
                    )
                }
            }
        }
    }



    sealed class CreateSessionResult {
        data class Success(val workoutId: Long) : CreateSessionResult()
        data class Conflict(val existingWorkoutId: Long) : CreateSessionResult()
    }

    sealed class CopyWorkoutResult {
        data class Success(val workoutId: Long) : CopyWorkoutResult()
        data class Conflict(val existingWorkoutId: Long) : CopyWorkoutResult()
    }

    data class InsertExerciseResult(
        val plannedExerciseId: Long,
        val setIdMap: Map<Int, Long>
    )


}


