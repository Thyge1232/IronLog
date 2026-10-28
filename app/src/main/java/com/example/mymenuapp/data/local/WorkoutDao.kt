package com.example.mymenuapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.OneRMCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class PlannedExerciseWithSets(
    @Embedded val exercise: PlannedExercise,
    @Relation(
        parentColumn = "id",
        entityColumn = "plannedExerciseId"
    )
    val sets: List<SetInput>
)
data class ExerciseOrderUpdate(
    val id: Long,
    val newOrder: Int
)

data class ExerciseNoteTuple(
    @ColumnInfo(name = "scheduledDate") val date: LocalDate,
    @ColumnInfo(name = "notes") val notes: String
)




@Dao
interface WorkoutDao {

    companion object {
        // Sentinel for "no session to exclude" on historical-best queries: no row can carry
        // it, so the exclusion is a no-op instead of an optional parameter.
        const val NO_WORKOUT = -1L
    }

    @Transaction
    suspend fun insertSetAndRenumber(set: SetInput): Long {
        val newId = insertSetRaw(set)
        val allSets = getSetsForExerciseDirect(set.plannedExerciseId)
            .sortedWith(compareBy({ it.setNumber }, { it.id }))
        val now = System.currentTimeMillis()
        val updates = mutableListOf<SetInput>()
        allSets.forEachIndexed { index, s ->
            val expected = index + 1
            if (s.setNumber != expected) {
                updates.add(s.copy(setNumber = expected, updatedAt = now))
            }
        }
        if (updates.isNotEmpty()) {
            updateSets(updates)
        }
        return newId
    }

    @Query("""
SELECT SUM(s.volume)
FROM set_inputs s
JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
JOIN planned_workouts pw ON pe.workoutId = pw.id
WHERE pw.dayId = :dayId
AND pw.isCompleted = 1
AND s.isCompleted = 1
AND pe.isDeleted = 0
AND pw.scheduledDate = (
    SELECT MAX(pw2.scheduledDate)
    FROM planned_workouts pw2
    WHERE pw2.dayId = :dayId
    AND pw2.isCompleted = 1
    AND pw2.scheduledDate < :beforeDate
)
""")
    suspend fun getPreviousCompletedVolumeForDay(dayId: Long, beforeDate: String): Double?


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: PlannedExercise): Long

    @Query("UPDATE planned_exercises SET notes = :notes, updatedAt = :now WHERE id = :plannedExerciseId")
    suspend fun updateExerciseNotes(
        plannedExerciseId: Long,
        notes: String?,
        now: Long = System.currentTimeMillis()
    )

    @Query("""
        SELECT pw.scheduledDate AS scheduledDate, pe.notes AS notes
        FROM planned_exercises pe
        INNER JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE pe.exerciseId = :exerciseId
          AND pw.scheduledDate < :date
          AND pe.notes IS NOT NULL
          AND TRIM(pe.notes) != ''
        ORDER BY pw.scheduledDate DESC
        LIMIT 10
    """)
    suspend fun getPreviousNotesForExercise(exerciseId: Long, date: LocalDate): List<ExerciseNoteTuple>


    @Query("UPDATE planned_exercises SET progressionStrategyJson = NULL WHERE id = :id")
    suspend fun clearProgressionStrategy(id: Long)
    @Query("UPDATE planned_exercises SET progressionStrategyJson = :json WHERE id = :exerciseId")
    suspend fun updateProgressionStrategyJson(exerciseId: Long, json: String)
    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId IN (:exerciseIds) ORDER BY setNumber ASC")
    suspend fun getSetsForMultipleExercises(exerciseIds: List<Long>): List<SetInput>

    @Query("DELETE FROM planned_workouts WHERE id = :workoutId")
    suspend fun deleteWorkoutById(workoutId: Long)

    @Transaction
    suspend fun updateAllExerciseOrders(updates: List<ExerciseOrderUpdate>) {
        updates.forEach { update ->
            updateSingleExerciseOrder(update.id, update.newOrder)
        }
    }

    @Query("UPDATE planned_exercises SET `order` = :newOrder WHERE id = :id")
    suspend fun updateSingleExerciseOrder(id: Long, newOrder: Int)

    @Query("UPDATE planned_exercises SET `order` = :order WHERE id = :id")
    suspend fun updateExerciseOrder(id: Long, order: Int)

    @Query("DELETE FROM planned_exercises WHERE id = :exerciseId")
    suspend fun deletePlannedExercise(exerciseId: Long)

    @Transaction
    suspend fun renumberSetsForExercise(plannedExerciseId: Long) {
        val sets = getSetsForExerciseDirect(plannedExerciseId).sortedBy { it.id }
        val now = System.currentTimeMillis()
        val renumbered = sets.mapIndexed { index, set ->
            val expectedNumber = index + 1
            if (set.setNumber != expectedNumber) {
                set.copy(setNumber = expectedNumber, updatedAt = now)
            } else {
                set
            }
        }
        val hasChanges = renumbered.zip(sets).any { (new, old) -> new.setNumber != old.setNumber }
        if (hasChanges) {
            updateSets(renumbered)
        }
    }

    @Query("UPDATE planned_exercises SET isDeleted = 0 WHERE id = :plannedExerciseId")
    suspend fun restoreDeletedExercise(plannedExerciseId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetRaw(set: SetInput): Long

    @Query("UPDATE set_inputs SET setNumber = :setNumber WHERE id = :setId")
    suspend fun updateSetNumber(setId: Long, setNumber: Int)


    @Query("UPDATE planned_exercises SET isDeleted = 1 WHERE id = :plannedExerciseId")
    suspend fun softDeleteExercise(plannedExerciseId: Long)


    @Transaction
    @Query("SELECT * FROM planned_exercises WHERE workoutId = :workoutId AND isDeleted = 0 ORDER BY `order` ASC")
    fun getExercisesWithSetsFlow(workoutId: Long): Flow<List<PlannedExerciseWithSets>>

    @Transaction
    @Query("SELECT * FROM planned_exercises WHERE workoutId = :workoutId AND isDeleted = 0 ORDER BY `order` ASC")
    suspend fun getExercisesWithSetsDirect(workoutId: Long): List<PlannedExerciseWithSets>


    @Query(
        """
        SELECT * FROM planned_workouts 
        WHERE programId = :programId AND isCompleted = 1 
        ORDER BY scheduledDate DESC LIMIT 1
    """
    )
    suspend fun getLastCompletedWorkoutForProgram(programId: Long): PlannedWorkout?

    @Query("UPDATE planned_exercises SET exerciseId = :newExerciseId WHERE id = :plannedExerciseId")
    suspend fun updateExerciseTemplate(plannedExerciseId: Long, newExerciseId: Long) // ✅ suspend tilføjet



    @Query(
        """
        SELECT * FROM planned_workouts 
        WHERE programId = :programId AND isCompleted = 1 
        AND scheduledDate >= :since
        ORDER BY scheduledDate ASC
    """
    )
    suspend fun getCompletedWorkoutsSince(programId: Long, since: LocalDate): List<PlannedWorkout>

    @Query("SELECT * FROM planned_exercises WHERE workoutId = :workoutId AND isDeleted = 0 ORDER BY `order` ASC")
    suspend fun getExercisesForWorkoutDirect(workoutId: Long): List<PlannedExercise>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: PlannedWorkout): Long

    @Update
    suspend fun updateWorkout(workout: PlannedWorkout)

    @Query("SELECT * FROM planned_workouts WHERE scheduledDate = :date")
    suspend fun getWorkoutByDate(date: LocalDate): PlannedWorkout?

    @Query("SELECT * FROM planned_exercises WHERE workoutId = :workoutId AND isDeleted = 0 ORDER BY `order` ASC")
    fun getExercisesForWorkoutFlow(workoutId: Long): Flow<List<PlannedExercise>>

    @Query(
        """
        SELECT * FROM planned_workouts 
        WHERE dayId = :dayId AND isCompleted = 1 
        ORDER BY scheduledDate DESC LIMIT 1
    """
    )
    suspend fun getLastCompletedWorkoutByDayId(dayId: Long): PlannedWorkout?

    @Query("""
    SELECT scheduledDate, dayType, isCompleted
    FROM planned_workouts
    WHERE dayType IS NOT NULL
      AND scheduledDate BETWEEN :start AND :end
""")
    suspend fun getDayTypesInRange(
        start: LocalDate,
        end: LocalDate
    ): List<DayTypeStatusEntry>

    data class DayTypeStatusEntry(
        val scheduledDate: LocalDate,
        val dayType: String,
        val isCompleted: Boolean
    )

    @Query(
        """
        SELECT s.* FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        WHERE pe.workoutId = :workoutId AND pe.exerciseId = :exerciseId
        ORDER BY s.setNumber ASC
    """
    )
    suspend fun getSetsByWorkoutAndExercise(workoutId: Long, exerciseId: Long): List<SetInput>

    @Query("SELECT * FROM planned_workouts WHERE isCompleted = 1 ORDER BY scheduledDate DESC")
    fun getAllCompletedWorkouts(): Flow<List<PlannedWorkout>>

    @Query("SELECT * FROM planned_workouts WHERE scheduledDate = :date")
    fun getWorkoutByDateFlow(date: LocalDate): Flow<PlannedWorkout?>

    @Query("SELECT * FROM planned_workouts WHERE dayType = :dayType AND isCompleted = 1 ORDER BY scheduledDate DESC LIMIT 1")
    suspend fun getLastCompletedWorkoutByDayType(dayType: String): PlannedWorkout?

    @Query("SELECT * FROM planned_workouts WHERE isCompleted = 0 AND scheduledDate = :date LIMIT 1")
    suspend fun getWorkoutForDate(date: LocalDate): PlannedWorkout?

    @Query("SELECT * FROM planned_workouts WHERE scheduledDate = :date LIMIT 1")
    suspend fun getAnyWorkoutForDate(date: LocalDate): PlannedWorkout?

    @Query("UPDATE planned_workouts SET bodyweightKg = :weight WHERE id = :workoutId")
    suspend fun updateBodyweight(workoutId: Long, weight: Double)

    @Query("UPDATE planned_workouts SET isCompleted = 1 WHERE id = :workoutId")
    suspend fun markWorkoutComplete(workoutId: Long)

    // Pakke B: also freeze duration + periodization marker atomically with the complete
    // flag (same transaction via completeWorkoutAndProgressTargets). updatedAt left
    // untouched on purpose to preserve existing behaviour (separate concern).
    @Query("""
        UPDATE planned_workouts
        SET isCompleted = 1,
            sleepQuality = :sleep,
            lifeStress = :stress,
            sessionFatigueRating = :fatigueRating,
            bodyweightKg = :bodyweightKg,
            durationMinutes = :durationMinutes,
            blockType = :blockType,
            weekInBlock = :weekInBlock,
            sessionStartedAt = :sessionStartedAt
        WHERE id = :workoutId
    """)
    suspend fun markWorkoutCompleteWithSurvey(
        workoutId: Long,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Float?,
        bodyweightKg: Double?,
        durationMinutes: Long?,
        blockType: String?,
        weekInBlock: Int?,
        sessionStartedAt: Long?
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<PlannedExercise>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<SetInput>): List<Long>

    @Transaction
    suspend fun copyWorkoutTransaction(
        sourceWorkoutId: Long,
        targetWorkoutId: Long,
        exercises: List<PlannedExerciseWithSets>
    ) {
        exercises.forEach { relation ->
            val newExerciseId = insertExercise(
                relation.exercise.copy(id = 0L, workoutId = targetWorkoutId)
            )
            insertSets(relation.sets.map { it.copy(id = 0L, plannedExerciseId = newExerciseId) })
        }
    }

    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId = :plannedExerciseId ORDER BY setNumber ASC")
    fun getSetsForExerciseFlow(plannedExerciseId: Long): Flow<List<SetInput>>
    // Direkt suspend query for race-free reads (bruges i addSetToExercise)
    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId = :plannedExerciseId ORDER BY setNumber ASC")
    suspend fun getSetsForExerciseDirect(plannedExerciseId: Long): List<SetInput>
    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId IN (:ids) ORDER BY setNumber ASC")
    suspend fun getSetsForPlannedExercises(ids: List<Long>): List<SetInput>

    @Query("SELECT * FROM planned_exercises WHERE id = :id")
    suspend fun getPlannedExerciseById(id: Long): PlannedExercise?

    // EFTER:
    @Query("""
UPDATE set_inputs 
SET weight = :weight, 
    reps = :reps, 
    rpe = :rpe, 
    volume = :volume, 
    estimated1RM = :estimated1RM,
    updatedAt = :now
WHERE id = :id
""")
    suspend fun updateSetMetrics(
        id: Long,
        weight: Double,
        reps: Int,
        rpe: Float?,
        volume: Double,
        estimated1RM: Double,
        now: Long
    )


    @Query("DELETE FROM planned_exercises WHERE workoutId = :workoutId")
    suspend fun deleteExercisesByWorkoutId(workoutId: Long)

    @Query("DELETE FROM set_inputs WHERE plannedExerciseId IN (SELECT id FROM planned_exercises WHERE workoutId = :workoutId)")
    suspend fun deleteAllSetsForWorkout(workoutId: Long)

    @Transaction
    suspend fun deleteWorkoutCascade(workoutId: Long) {
        deleteAllSetsForWorkout(workoutId)
        deleteExercisesByWorkoutId(workoutId)
        deleteWorkoutById(workoutId)
    }


    @Query("SELECT * FROM set_inputs WHERE id = :setId")
    suspend fun getSetById(setId: Long): SetInput?
    @Query("""
    UPDATE planned_exercises 
    SET nextSessionTargetWeight = :weight, 
        nextSessionTargetReps = :reps, 
        nextSessionTargetRpe = :rpe,
        consecutive_failures = :failures,
        updatedAt = :now
    WHERE id = :plannedExerciseId
""")
    suspend fun updateNextSessionTargets(
        plannedExerciseId: Long,
        weight: Double?,
        reps: Int,
        rpe: Float,
        failures: Int,
        now: Long = System.currentTimeMillis()
    )

    @Query("UPDATE set_inputs SET setNumber = :newNumber, updatedAt = :now WHERE id = :id")
    suspend fun updateSetNumber(id: Long, newNumber: Int, now: Long)


    @Transaction
    suspend fun deleteSetAndRenumber(setId: Long) {
        val setToDelete = getSetById(setId) ?: return
        val exerciseId = setToDelete.plannedExerciseId

        deleteSetById(setId)

        val remainingSets = getSetsForExerciseDirect(exerciseId)
        if (remainingSets.isEmpty()) return

        val now = System.currentTimeMillis()
        val renumberedSets = remainingSets.mapIndexed { index, setInput ->
            val expectedNumber = index + 1
            if (setInput.setNumber != expectedNumber) {
                setInput.copy(setNumber = expectedNumber, updatedAt = now)
            } else {
                setInput
            }
        }

        val hasChanges = renumberedSets.zip(remainingSets).any { (new, old) ->
            new.setNumber != old.setNumber
        }

        if (hasChanges) {
            updateSets(renumberedSets)
        }
    }

    @Query("DELETE FROM set_inputs WHERE plannedExerciseId = :plannedExerciseId")
    suspend fun deleteSetsByPlannedExercise(plannedExerciseId: Long)

    @Update
    suspend fun updatePlannedExercise(exercise: PlannedExercise)


    @Update
    suspend fun updateSets(sets: List<SetInput>)

    @Query("DELETE FROM set_inputs WHERE id = :setId")
    suspend fun deleteSetById(setId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlannedExercises(exercises: List<PlannedExercise>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlannedWorkout(workout: PlannedWorkout): Long

    @Query("SELECT * FROM planned_exercises WHERE workoutId = :workoutId AND isDeleted = 0 ORDER BY `order` ASC")
    suspend fun getExercisesForWorkout(workoutId: Long): List<PlannedExercise>

    @Update
    suspend fun updateSet(set: SetInput)

    @Query(
        """
        UPDATE set_inputs 
        SET weight = :weight, volume = :volume, estimated1RM = :estimated1RM, updatedAt = :now 
        WHERE id = :id
    """
    )
    suspend fun updateWeightAndMetrics(
        id: Long,
        weight: Double,
        volume: Double,
        estimated1RM: Double,
        now: Long
    )

    @Query(
        """
        UPDATE set_inputs 
        SET reps = :reps, volume = :volume, estimated1RM = :estimated1RM, updatedAt = :now 
        WHERE id = :id
    """
    )
    suspend fun updateRepsAndMetrics(
        id: Long,
        reps: Int,
        volume: Double,
        estimated1RM: Double,
        now: Long
    )

    @Query("UPDATE set_inputs SET isCompleted = :completed, updatedAt = :now WHERE id = :id")
    suspend fun updateCompleted(id: Long, completed: Boolean, now: Long)

// An RPE edit changes e1RM, so recompute and write both in one transaction; the stale
// column was the exact source P0a paper-patched on read. volume is weight*reps and is
// RPE-independent, so it is intentionally left untouched.
    @Transaction
    suspend fun updateRpe(id: Long, rpe: Float?, now: Long) {
        val set = getSetById(id) ?: return
        val estimated1RM = OneRMCalculator.estimate1RM(set.weight, set.reps, rpe)
        updateRpeAndEstimated1RM(id, rpe, estimated1RM, now)
    }

    @Query(
        """
    UPDATE set_inputs
    SET rpe = :rpe, estimated1RM = :estimated1RM, updatedAt = :now
    WHERE id = :id
    """
    )
    suspend fun updateRpeAndEstimated1RM(id: Long, rpe: Float?, estimated1RM: Double, now: Long)

    @Query("""
WITH latest_dates AS (
    SELECT pe.exerciseId, MAX(pw.scheduledDate) as maxDate
    FROM set_inputs s
    JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
    JOIN planned_workouts pw ON pe.workoutId = pw.id
    WHERE s.isCompleted = 1 
      AND pe.isDeleted = 0
      AND pe.exerciseId IN (:exerciseIds)
      AND pw.scheduledDate < :currentDate
    GROUP BY pe.exerciseId
)
SELECT s.*, pe.exerciseId as exerciseTemplateId
FROM set_inputs s
JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
JOIN planned_workouts pw ON pe.workoutId = pw.id
JOIN latest_dates ld ON pe.exerciseId = ld.exerciseId AND pw.scheduledDate = ld.maxDate
WHERE pe.exerciseId IN (:exerciseIds)
AND s.isCompleted = 1
AND pe.isDeleted = 0
ORDER BY s.setNumber ASC
""")
    suspend fun getHistoryForExercises(exerciseIds: List<Long>, currentDate: LocalDate): List<SetInputWithTemplateId>

    data class SetInputWithTemplateId(
        @Embedded val setInput: SetInput,
        val exerciseTemplateId: Long
    )

    @Query(
        """
        SELECT 
            pw.scheduledDate as date,
            SUM(s.volume) as totalVolume
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE pw.scheduledDate BETWEEN :startDate AND :endDate 
          AND s.isCompleted = 1
          AND pe.isDeleted = 0
        GROUP BY pw.scheduledDate
        ORDER BY pw.scheduledDate ASC
    """
    )
    fun getDailyVolumeFlow(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyVolume>>

    @Query("""
        SELECT * FROM planned_workouts pw
        WHERE pw.isCompleted = 1
        AND EXISTS (
            SELECT 1 FROM set_inputs s
            JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
            WHERE pe.workoutId = pw.id
            AND s.isCompleted = 1
            AND pe.isDeleted = 0
        )
        ORDER BY pw.scheduledDate DESC
        LIMIT :limit
    """)
    suspend fun getRecentCompletedWorkouts(limit: Int): List<PlannedWorkout>

    // The completed-set filter sits in the join, not in WHERE, so a session with no completed set
    // still returns (exerciseCount, 0.0) instead of no row. COUNT(DISTINCT) because the set join
    // multiplies the exercise rows — COUNT(*) would count sets.
    @Query("""
        SELECT pw.id AS workoutId,
               COUNT(DISTINCT pe.id) AS exerciseCount,
               COALESCE(SUM(s.volume), 0) AS totalVolumeKg
        FROM planned_workouts pw
        LEFT JOIN planned_exercises pe ON pe.workoutId = pw.id AND pe.isDeleted = 0
        LEFT JOIN set_inputs s ON s.plannedExerciseId = pe.id AND s.isCompleted = 1
        WHERE pw.id IN (:workoutIds)
        GROUP BY pw.id
    """)
    suspend fun getSessionStats(workoutIds: List<Long>): List<SessionStatsRow>

    // PR-01: RPE is not required. `excludeWorkoutId` is mandatory — sets persist as logged, so
    // without it the record already contains today's work. Rep ceiling matches PrCalculator.
    @Query("""
    SELECT
    pe.exerciseId,
    MAX(s.estimated1RM) as personalRecord
    FROM set_inputs s
    JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
    WHERE pe.exerciseId IN (:exerciseIds)
    AND s.isCompleted = 1
    AND s.estimated1RM > 0
    AND s.reps BETWEEN 1 AND :repCeiling
    AND pe.isDeleted = 0
    AND pe.workoutId != :excludeWorkoutId
    GROUP BY pe.exerciseId
    """)
    suspend fun getPersonalRecordsForExercises(
        exerciseIds: List<Long>,
        excludeWorkoutId: Long,
        repCeiling: Int = OneRMCalculator.E1RM_RELIABLE_REP_CEILING
    ): List<ExercisePR>

    // Null when the session predates durationMinutes (MIGRATION_32_33 had no backfill);
    // the caller must treat "no comparison" as a real answer, not zero.
    @Query("""
    SELECT pw.durationMinutes
    FROM planned_workouts pw
    WHERE pw.dayId = :dayId
    AND pw.isCompleted = 1
    AND pw.durationMinutes IS NOT NULL
    AND pw.scheduledDate < :beforeDate
    ORDER BY pw.scheduledDate DESC
    LIMIT 1
    """)
    suspend fun getPreviousCompletedDurationForDay(dayId: Long, beforeDate: String): Long?

    // getSummaryStatsInRange lived here — same story, no callers and no isDeleted filter. Its
    // COUNT(*) was also counting SETS while calling the column workoutCount, which is a second
    // reason not to keep it warm for a future caller to trust.


    // app/src/main/java/com/example/mymenuapp/data/local/WorkoutDao.kt
// Tilføj efter getPersonalRecordsForExercises:

    data class BlockPR(
        val exerciseId: Long,
        val blockType: String,
        val blockBest1RM: Double
    )

    @Query("""
    SELECT
        pe.exerciseId,
        pw.blockType,
        MAX(s.estimated1RM) as blockBest1RM
    FROM set_inputs s
    JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
    JOIN planned_workouts pw ON pe.workoutId = pw.id
    WHERE pe.exerciseId IN (:exerciseIds)
    AND s.isCompleted = 1
    AND s.estimated1RM > 0
    AND s.reps BETWEEN 1 AND :repCeiling
    AND pe.isDeleted = 0
    AND pw.blockType = :blockType
    AND pw.id != :excludeWorkoutId
    GROUP BY pe.exerciseId
""")
    suspend fun getBlockPRsForExercises(
        exerciseIds: List<Long>,
        blockType: String,
        excludeWorkoutId: Long,
        repCeiling: Int = OneRMCalculator.E1RM_RELIABLE_REP_CEILING
    ): List<BlockPR>

    // Enkelt-øvelse variant (bruges i session-rapport)
    @Query("""
    SELECT MAX(s.estimated1RM)
    FROM set_inputs s
    JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
    JOIN planned_workouts pw ON pe.workoutId = pw.id
    WHERE pe.exerciseId = :exerciseId
    AND s.isCompleted = 1
    AND s.estimated1RM > 0
    AND s.reps BETWEEN 1 AND :repCeiling
    AND pe.isDeleted = 0
    AND pw.blockType = :blockType
""")
    suspend fun getBlockPRForExercise(
        exerciseId: Long,
        blockType: String,
        repCeiling: Int = OneRMCalculator.E1RM_RELIABLE_REP_CEILING
    ): Double?


    @Query("""
    UPDATE planned_exercises SET targetWeight = :weight
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun updateOpenPlannedExerciseWeight(exerciseId: Long, weight: Double?)

    @Query("""
    UPDATE planned_exercises SET targetRpe = :rpe
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun updateOpenPlannedExerciseRpe(exerciseId: Long, rpe: Float?)

    @Query("""
    UPDATE planned_exercises SET targetReps = :reps
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun updateOpenPlannedExerciseReps(exerciseId: Long, reps: Int)

    @Query("""
    UPDATE planned_exercises SET targetWeight = :weight
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND dayId = :dayId AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun updateOpenPlannedExerciseWeightForDay(exerciseId: Long, dayId: Long, weight: Double?)

    @Query("""
    UPDATE planned_exercises SET targetRpe = :rpe
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND dayId = :dayId AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun updateOpenPlannedExerciseRpeForDay(exerciseId: Long, dayId: Long, rpe: Float?)

    @Query("""
    UPDATE planned_exercises SET targetReps = :reps
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND dayId = :dayId AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun updateOpenPlannedExerciseRepsForDay(exerciseId: Long, dayId: Long, reps: Int)

    @Query("""
    SELECT * FROM planned_exercises
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun getOpenPlannedExercisesForExercise(exerciseId: Long): List<PlannedExercise>

    @Query("""
    SELECT * FROM planned_exercises
    WHERE exerciseId = :exerciseId AND isDeleted = 0
    AND workoutId IN (SELECT id FROM planned_workouts WHERE isCompleted = 0 AND dayId = :dayId AND programId IN (SELECT id FROM program_templates WHERE isActive = 1))
    """)
    suspend fun getOpenPlannedExercisesForExerciseAndDay(exerciseId: Long, dayId: Long): List<PlannedExercise>

    @Query("UPDATE planned_exercises SET targetWeight = :weight, targetRpe = :rpe, targetReps = :reps WHERE id = :id")
    suspend fun restorePlannedExerciseTargets(id: Long, weight: Double?, rpe: Float?, reps: Int)

    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId IN (:exerciseIds) ORDER BY setNumber ASC")
    fun getSetsForMultipleExercisesFlow(exerciseIds: List<Long>): Flow<List<SetInput>>

    data class DailyVolume(val date: LocalDate, val totalVolume: Double)
    data class SessionStatsRow(
        val workoutId: Long,
        val exerciseCount: Int,
        val totalVolumeKg: Double
    )
    data class ExercisePR(val exerciseId: Long, val personalRecord: Double)
    // DailyMax1RM and SummaryStats went with the two queries that returned them — a row type
    // with no query is the next agent's invitation to write the query back.
}