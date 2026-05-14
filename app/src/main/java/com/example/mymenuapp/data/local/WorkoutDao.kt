package com.example.mymenuapp.data.local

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
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// ─────────────────────────────────────────────────────────
// 1. RELATION POJO (Ligger KORREKT uden for selve DAO'en)
// Denne fortæller Room, at den skal slå PlannedExercise og SetInputs sammen atomisk
// ─────────────────────────────────────────────────────────
data class PlannedExerciseWithSets(
    @Embedded val exercise: PlannedExercise,
    @Relation(
        parentColumn = "id", // ID på PlannedExercise
        entityColumn = "plannedExerciseId" // Fremmednøgle i SetInput
    )
    val sets: List<SetInput>
)
data class ExerciseOrderUpdate(
    val id: Long,
    val newOrder: Int
)


@Dao
interface WorkoutDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: PlannedExercise): Long

    @Query("UPDATE planned_exercises SET progressionStrategyJson = NULL WHERE id = :id")
    suspend fun clearProgressionStrategy(id: Long)
    @Query("SELECT * FROM planned_exercises WHERE progressionStrategyJson IS NULL AND backoffPercentage IS NOT NULL")
    suspend fun getExercisesNeedingMigration(): List<PlannedExercise>
    @Query("UPDATE planned_exercises SET progressionStrategyJson = :json WHERE id = :exerciseId")
    suspend fun updateProgressionStrategyJson(exerciseId: Long, json: String)
    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId IN (:exerciseIds) ORDER BY setNumber ASC")
    suspend fun getSetsForMultipleExercises(exerciseIds: List<Long>): List<SetInput>

    @Query("DELETE FROM planned_workouts WHERE id = :workoutId")
    suspend fun deleteWorkoutById(workoutId: Long)

    // Opdaterer alle rækkefølger i én hurtig omgang (Transaction)
    @Transaction
    suspend fun updateAllExerciseOrders(updates: List<ExerciseOrderUpdate>) {
        updates.forEach { update ->
            updateSingleExerciseOrder(update.id, update.newOrder)
        }
    }

    @Query("UPDATE planned_exercises SET `order` = :newOrder WHERE id = :id")
    suspend fun updateSingleExerciseOrder(id: Long, newOrder: Int) // ✅ suspend tilføjet

    @Query("UPDATE planned_exercises SET `order` = :order WHERE id = :id")
    suspend fun updateExerciseOrder(id: Long, order: Int) // ✅ suspend tilføjet

    @Query("DELETE FROM planned_exercises WHERE id = :exerciseId")
    suspend fun deletePlannedExercise(exerciseId: Long)

    // WorkoutDao
    @Query("""
    SELECT COUNT(DISTINCT pw.id)
    FROM planned_workouts pw
    JOIN planned_exercises pe ON pw.id = pe.workoutId
    WHERE pe.exerciseId = :exerciseId
      AND pw.scheduledDate >= :since
      AND pw.isCompleted = 1
      AND pe.isDeleted = 0
""")
    suspend fun getSessionCountForExerciseSince(exerciseId: Long, since: LocalDate): Int

    @Query("UPDATE planned_exercises SET isDeleted = 0 WHERE id = :plannedExerciseId")
    suspend fun restoreDeletedExercise(plannedExerciseId: Long)


    @Query("UPDATE planned_exercises SET isDeleted = 1 WHERE id = :plannedExerciseId")
    suspend fun softDeleteExercise(plannedExerciseId: Long)

    // ─────────────────────────────────────────────────────────
    // VORES NYE "SINGLE FLOW" LØSNING
    // ─────────────────────────────────────────────────────────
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

    // ─────────────────────────────────────────────────────────
    // EKSISTERENDE QUERIES
    // ─────────────────────────────────────────────────────────
// Database Model (Relation)
    data class CompleteWorkout(
        @Embedded val workout: PlannedWorkout,
        @Relation(
            parentColumn = "id",
            entityColumn = "workoutId"
        )
        val exercises: List<PlannedExerciseWithSets> // En anden relation der indeholder sæt
    )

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

    @Query("UPDATE planned_workouts SET isCompleted = 1 WHERE id = :workoutId")
    suspend fun markWorkoutComplete(workoutId: Long)

    @Query("UPDATE planned_workouts SET isCompleted = 1, sleepQuality = :sleep, lifeStress = :stress, sessionFatigueRating = :fatigueRating WHERE id = :workoutId")
    suspend fun markWorkoutCompleteWithSurvey(
        workoutId: Long,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Int?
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

    @Query("""
    UPDATE set_inputs 
    SET weight = :weight, 
        reps = :reps, 
        rpe = :rpe, 
        volume = :volume, 
        estimated1RM = :estimated1RM,
        isAutoGenerated = :isAutoGenerated,
        isCompleted = 1,
        updatedAt = :now
    WHERE id = :id
""")
    suspend fun updateSetComplete(
        id: Long,
        weight: Double,
        reps: Int,
        rpe: Float?,
        volume: Double,
        estimated1RM: Double,
        isAutoGenerated: Boolean,
        now: Long
    )


    // WorkoutDao.kt – tilføj følgende metoder

    @Query("DELETE FROM planned_exercises WHERE workoutId = :workoutId")
    suspend fun deleteExercisesByWorkoutId(workoutId: Long)

    /**
     * Henter et enkelt SetInput ud fra dets ID.
     */
    @Query("SELECT * FROM set_inputs WHERE id = :setId")
    suspend fun getSetById(setId: Long): SetInput?
    @Query("""
    UPDATE planned_exercises 
    SET nextSessionTargetWeight = :weight, 
        nextSessionTargetReps = :reps, 
        nextSessionTargetRpe = :rpe,
        consecutiveFailures = :failures,
        updatedAt = :now
    WHERE id = :plannedExerciseId
""")
    suspend fun updateNextSessionTargets( // ✅ FIX: suspend tilføjet!
        plannedExerciseId: Long,          // ✅ FIX: Navn ændret til PK for klarhed
        weight: Double,
        reps: Int,
        rpe: Float,
        failures: Int,
        now: Long = System.currentTimeMillis()
    )
    /**
     * Opdaterer setNumber for et specifikt sæt.
     */
    @Query("UPDATE set_inputs SET setNumber = :newNumber, updatedAt = :now WHERE id = :id")
    suspend fun updateSetNumber(id: Long, newNumber: Int, now: Long)

    /**
     * Atomisk sletning af et sæt efterfulgt af renummerering af de resterende sæt.
     * Hele operationen kører i én databasetransaktion.
     */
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

        // Læsbar og sikker diffing via zip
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

    // ─────────────────────────────────────────────────────────
    // FASE 2.1: GRANULÆRE UPDATE-QUERIES (Mixed Persistence)
    // ─────────────────────────────────────────────────────────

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

    @Query("UPDATE set_inputs SET rpe = :rpe, updatedAt = :now WHERE id = :id")
    suspend fun updateRpe(id: Long, rpe: Float?, now: Long)

    @Query("UPDATE set_inputs SET note = :note, updatedAt = :now WHERE id = :id")
    suspend fun updateNote(id: Long, note: String, now: Long)

    // ─────────────────────────────────────────────────────────
    // HISTORIE & ANALYTICS
    // ─────────────────────────────────────────────────────────

    @Query("""
    WITH latest_dates AS (
        SELECT pe.exerciseId, MAX(pw.scheduledDate) as maxDate
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE s.isCompleted = 1 AND pe.isDeleted = 0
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
    suspend fun getHistoryForExercises(exerciseIds: List<Long>): List<SetInputWithTemplateId>

    data class SetInputWithTemplateId(
        @Embedded val setInput: SetInput,
        val exerciseTemplateId: Long
    )

    @Query(
        """
        SELECT COUNT(DISTINCT pw.id)
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE pe.exerciseId = :exerciseId
          AND s.isCompleted = 1
          AND s.estimated1RM > 0
    """
    )
    suspend fun getSessionCountForExercise(exerciseId: Long): Int

    @Query(
        """
        SELECT MAX(s.estimated1RM)
        FROM set_inputs s
        WHERE s.plannedExerciseId IN (
            SELECT id FROM planned_exercises WHERE workoutId = :workoutId AND exerciseId = :exerciseId
        ) AND s.isCompleted = 1
    """
    )
    suspend fun getSessionMaxE1RM(workoutId: Long, exerciseId: Long): Double?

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

    @Query("SELECT * FROM planned_workouts WHERE isCompleted = 1 ORDER BY scheduledDate DESC LIMIT :limit")
    suspend fun getRecentCompletedWorkouts(limit: Int): List<PlannedWorkout>

    @Query(
        """
        SELECT 
            pw.scheduledDate as date,
            MAX(s.estimated1RM) as max1RM
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE pe.exerciseId = :exerciseTemplateId 
          AND s.isCompleted = 1
          AND s.estimated1RM > 0
        GROUP BY pw.scheduledDate
        ORDER BY pw.scheduledDate ASC
    """
    )
    fun get1RMProgressionForExercise(exerciseTemplateId: Long): Flow<List<DailyMax1RM>>

    @Query(
        """
        SELECT 
            pe.exerciseId,
            MAX(s.estimated1RM) as personalRecord
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        WHERE pe.exerciseId IN (:exerciseIds)
          AND s.isCompleted = 1
          AND s.estimated1RM > 0
        GROUP BY pe.exerciseId
    """
    )
    suspend fun getPersonalRecordsForExercises(exerciseIds: List<Long>): List<ExercisePR>

    @Query(
        """
        SELECT 
            COUNT(*) as workoutCount,
            SUM(s.volume) as totalVolume,
            AVG(s.estimated1RM) as avg1RM
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE pw.scheduledDate BETWEEN :startDate AND :endDate
          AND s.isCompleted = 1
    """
    )
    suspend fun getSummaryStatsInRange(startDate: LocalDate, endDate: LocalDate): SummaryStats?


    @Query(
        """
        SELECT MAX(s.estimated1RM)
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        WHERE pe.exerciseId = :exerciseId AND s.isCompleted = 1
    """
    )
    suspend fun getPersonalRecordForExercise(exerciseId: Long): Double?

    @Query(
        """
        SELECT 
            e.primaryMuscles as muscleGroups,
            COUNT(*) as hardSets,
            SUM(s.volume) as totalVolume
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        JOIN exercises e ON pe.exerciseId = e.id
        WHERE pw.scheduledDate >= :weekStart
          AND s.isCompleted = 1
            AND s.rpe IS NOT NULL
            AND s.rpe >= 7.0
        GROUP BY e.primaryMuscles
    """
    )
    fun getWeeklyHardSetsPerMuscleGroup(weekStart: LocalDate): Flow<List<WeeklyMuscleVolume>>

    @Query("SELECT * FROM set_inputs WHERE plannedExerciseId IN (:exerciseIds) ORDER BY setNumber ASC")
    fun getSetsForMultipleExercisesFlow(exerciseIds: List<Long>): Flow<List<SetInput>>

    // Data classes indlejret i DAO'en for statistik
    data class DailyVolume(val date: LocalDate, val totalVolume: Double)
    data class DailyMax1RM(val date: LocalDate, val max1RM: Double)
    data class ExercisePR(val exerciseId: Long, val personalRecord: Double)
    data class SummaryStats(val workoutCount: Int, val totalVolume: Double?, val avg1RM: Double?)
    data class WeeklyMuscleVolume(
        val muscleGroups: String,
        val hardSets: Int,
        val totalVolume: Double
    )
}