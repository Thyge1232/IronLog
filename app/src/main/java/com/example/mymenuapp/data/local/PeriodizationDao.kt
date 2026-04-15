package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.mymenuapp.data.models.DeloadModifier
import com.example.mymenuapp.data.models.DeloadStatus
import com.example.mymenuapp.data.models.DeloadSuggestion
import com.example.mymenuapp.data.models.RpeTrend
import java.time.LocalDate
@Dao
interface PeriodizationDao {


    @Query("""
        SELECT s.weight, s.reps, s.rpe
        FROM set_inputs s
        JOIN planned_exercises pe ON s.plannedExerciseId = pe.id
        JOIN planned_workouts pw ON pe.workoutId = pw.id
        WHERE pe.exerciseId = :exerciseTemplateId
          AND s.isCompleted = 1
          AND s.setNumber = 1
        ORDER BY pw.scheduledDate DESC
        LIMIT 1
    """)
    suspend fun getLastTopSetForExercise(exerciseTemplateId: Long): TopSetProjection?

    data class TopSetProjection(
        val weight: Double,
        val reps: Int,
        val rpe: Float
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRpeTrend(trend: RpeTrend)

    @Query("SELECT * FROM rpe_trend WHERE exerciseId = :exerciseId ORDER BY date ASC")
    suspend fun getRpeTrendForExercise(exerciseId: Long): List<RpeTrend>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeloadSuggestion(suggestion: DeloadSuggestion)

    @Query("SELECT * FROM deload_suggestions WHERE status = 'PENDING' ORDER BY dateSuggested DESC LIMIT 1")
    suspend fun getPendingDeloadSuggestion(): DeloadSuggestion?

    @Query("UPDATE deload_suggestions SET status = :status WHERE id = :id")
    suspend fun updateDeloadSuggestionStatus(id: Long, status: DeloadStatus)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeloadModifier(modifier: DeloadModifier)

    @Query("SELECT * FROM deload_modifiers WHERE expiresAt >= :today")
    suspend fun getActiveDeloadModifiers(today: LocalDate): List<DeloadModifier>

    @Query("DELETE FROM deload_modifiers WHERE expiresAt < :today")
    suspend fun deleteExpiredDeloadModifiers(today: LocalDate)

    @Query("""
        UPDATE planned_exercises 
        SET nextSessionTargetWeight = :weight,
            nextSessionTargetReps = :reps,
            nextSessionTargetRpe = :rpe,
            updatedAt = :now
        WHERE id = :id
    """)
    suspend fun updateNextSessionTargets(
        id: Long,
        weight: Double,
        reps: Int,
        rpe: Float,
        now: Long
    )

    @Query("UPDATE planned_exercises SET consecutiveFailures = :value WHERE id = :id")
    suspend fun updateConsecutiveFailures(id: Long, value: Int)

    // Data classes til statistik (uændret)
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
