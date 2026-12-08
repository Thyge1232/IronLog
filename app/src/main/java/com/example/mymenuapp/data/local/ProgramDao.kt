package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ProgramDao {
    @Query("SELECT * FROM program_templates WHERE isActive = 1 LIMIT 1")
    fun getActiveProgramFlow(): Flow<ProgramTemplate?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProgram(program: ProgramTemplate): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWorkoutDay(day: WorkoutDayTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseSlots(slots: List<ExerciseSlot>)

    data class ProgramSummary(
        @Embedded val program: ProgramTemplate,
        val dayNames: String?,
        val daysCount: Int,                // training days only; rest days excluded (R3:LOGIC-017c)
        val restDaysInList: Int = 0,       // rest days in the list; rotationLength prefers it (R9:LOGIC-016)
        val exerciseCount: Int,            // COUNT exercise_slots pr. program (via day)
        val lastTrainedDate: LocalDate?    // MAX(planned_workouts.scheduledDate) WHERE isCompleted=1; null = aldrig kørt
    )

    @Query("""
    SELECT 
        pt.*,
        (SELECT GROUP_CONCAT(day_name, ', ')
           FROM (SELECT name AS day_name
                   FROM workout_day_templates
                  WHERE programId = pt.id AND isRestDay = 0
                  ORDER BY orderIndex)) as dayNames,
        (SELECT COUNT(*)
           FROM workout_day_templates
          WHERE programId = pt.id AND isRestDay = 0) as daysCount,
        (SELECT COUNT(*)
           FROM workout_day_templates
          WHERE programId = pt.id AND isRestDay = 1) as restDaysInList,
        COALESCE((
            SELECT COUNT(*)
            FROM exercise_slots es
            WHERE es.workoutDayId IN (
                SELECT id FROM workout_day_templates WHERE programId = pt.id
            )
        ), 0) as exerciseCount,
        (SELECT MAX(w.scheduledDate)
         FROM planned_workouts w
         WHERE w.programId = pt.id AND w.isCompleted = 1
        ) as lastTrainedDate
    FROM program_templates pt
    GROUP BY pt.id
    ORDER BY pt.isActive DESC, pt.name ASC
""")
    fun getAllProgramsDaySummary(): Flow<List<ProgramSummary>>

    @Transaction
    @Query("SELECT * FROM workout_day_templates WHERE id = :dayId")
    suspend fun getWorkoutDayWithSlotsSync(dayId: Long): WorkoutDayWithSlots?

    @Query("SELECT * FROM exercise_slots WHERE workoutDayId = :dayId ORDER BY orderIndex ASC")
    suspend fun getSlotsForDaySync(dayId: Long): List<ExerciseSlot>

    @Query("SELECT * FROM program_templates WHERE isDraft = 0 ORDER BY createdAt DESC")
    fun getAllPrograms(): Flow<List<ProgramTemplate>>

    @Query("SELECT * FROM program_templates WHERE id = :programId")
    suspend fun getProgramById(programId: Long): ProgramTemplate?

    @Query("SELECT * FROM workout_day_templates WHERE programId = :programId ORDER BY orderIndex ASC")
    fun getDaysForProgram(programId: Long): Flow<List<WorkoutDayTemplate>>

    @Query("SELECT * FROM workout_day_templates WHERE id = :dayId")
    suspend fun getWorkoutDayById(dayId: Long): WorkoutDayTemplate?

    @Query("DELETE FROM program_templates WHERE id = :programId")
    suspend fun deleteProgramById(programId: Long)

    // P-13: targeted name update; a read-modify-write would overwrite isActive/weekInBlock.
    @Query("UPDATE program_templates SET name = :name WHERE id = :programId")
    suspend fun renameProgram(programId: Long, name: String)

    @Transaction
    suspend fun activateProgram(programId: Long) {
        clearAllActive()
        setProgramActive(programId)
    }

    @Query("UPDATE program_templates SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE program_templates SET isActive = 1, isDraft = 0 WHERE id = :programId")
    suspend fun setProgramActive(programId: Long)

    data class WorkoutDayWithSlots(
        @Embedded val day: WorkoutDayTemplate,
        @Relation(
            parentColumn = "id",
            entityColumn = "workoutDayId"
        )
        val slots: List<ExerciseSlot>
    )

    @Transaction
    @Query("SELECT * FROM workout_day_templates WHERE programId = :programId ORDER BY orderIndex ASC")
    fun getDaysWithSlotsForProgram(programId: Long): Flow<List<WorkoutDayWithSlots>>

    @Transaction
    @Query("SELECT * FROM workout_day_templates WHERE programId = :programId ORDER BY orderIndex ASC")
    suspend fun getDaysWithSlotsForProgramSync(programId: Long): List<WorkoutDayWithSlots>

    @Update
    suspend fun updateProgram(program: ProgramTemplate)

    @Query(
        """
        UPDATE program_templates
        SET blockType = :blockType, weekInBlock = :weekInBlock, currentWeek = :currentWeek
        WHERE id = :id
        """
    )
    suspend fun advanceProgramToWeek(
        id: Long,
        blockType: String,
        weekInBlock: Int,
        currentWeek: Int
    )

    @Insert
    suspend fun insertDay(day: WorkoutDayTemplate): Long

    @Insert
    suspend fun insertSlot(slot: ExerciseSlot): Long

    @Query("SELECT * FROM workout_day_templates WHERE programId = :programId")
    suspend fun getDaysForProgramSync(programId: Long): List<WorkoutDayTemplate>

    @Query("DELETE FROM workout_day_templates WHERE id = :id")
    suspend fun deleteDayById(id: Long)

    @Query("DELETE FROM exercise_slots WHERE id = :id")
    suspend fun deleteSlotById(id: Long)

    @Update
    suspend fun updateDay(day: WorkoutDayTemplate)

    @Update
    suspend fun updateSlot(slot: ExerciseSlot)

    @Update
    suspend fun updateSlots(slots: List<ExerciseSlot>)

    /**
     * Diffs against the stored program so ids survive; an id that is gone is inserted again.
     */
    @Transaction
    suspend fun updateFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): List<Pair<Long, List<Long>>> {
        updateProgram(program)

        val currentDaysWithSlots = getDaysWithSlotsForProgramSync(program.id)
        val currentDayIds = currentDaysWithSlots.map { it.day.id }.toSet()
        val slotsByDayId = currentDaysWithSlots.associate { it.day.id to it.slots }
        val incomingDayIds = daysWithSlots.map { it.first.id }.filter { it > 0 }.toSet()
        (currentDayIds - incomingDayIds).forEach { deleteDayById(it) }

        return daysWithSlots.mapIndexed { dayIndex, (dayTemplate, slots) ->
            val dayIdToUse = when {
                dayTemplate.id <= 0 || dayTemplate.id !in currentDayIds ->
                    insertDay(dayTemplate.copy(id = 0, programId = program.id, orderIndex = dayIndex))
                else -> {
                    updateDay(dayTemplate.copy(programId = program.id, orderIndex = dayIndex))
                    dayTemplate.id
                }
            }

            val currentSlots = slotsByDayId[dayIdToUse] ?: emptyList()
            val currentSlotIds = currentSlots.map { it.id }.toSet()
            val incomingSlotIds = slots.map { it.id }.filter { it > 0 }.toSet()
            (currentSlotIds - incomingSlotIds).forEach { deleteSlotById(it) }

            val slotIds = slots.mapIndexed { slotIndex, slot ->
                when {
                    slot.id <= 0 || slot.id !in currentSlotIds ->
                        insertSlot(slot.copy(id = 0, workoutDayId = dayIdToUse, orderIndex = slotIndex))
                    else -> {
                        updateSlot(slot.copy(workoutDayId = dayIdToUse, orderIndex = slotIndex))
                        slot.id
                    }
                }
            }
            dayIdToUse to slotIds
        }
    }

    @Query("SELECT * FROM program_templates WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveProgram(): ProgramTemplate?

    @Query("SELECT * FROM exercises WHERE id = :exerciseId")
    suspend fun getExerciseById(exerciseId: Long): Exercise?

    @Query("SELECT * FROM exercise_slots WHERE workoutDayId = :dayId ORDER BY orderIndex ASC")
    suspend fun getSlotsForDay(dayId: Long): List<ExerciseSlot>

    @Query("SELECT * FROM planned_workouts WHERE programId = :programId AND isCompleted = 1 ORDER BY scheduledDate DESC LIMIT 1")
    suspend fun getLastCompletedWorkoutForProgram(programId: Long): PlannedWorkout?

    @Query("UPDATE exercise_slots SET targetWeight = :weight WHERE id = :slotId")
    suspend fun updateSlotWeightDirect(slotId: Long, weight: Double?)

    /** Session-driven weight change: remembers the replaced weight; an unchanged weight keeps the older marker. */
    @Query("UPDATE exercise_slots SET previousTargetWeight = CASE WHEN targetWeight IS NOT :weight THEN targetWeight ELSE previousTargetWeight END, targetWeight = :weight WHERE id = :slotId")
    suspend fun updateSlotWeightFromWorkout(slotId: Long, weight: Double?)

    @Query("UPDATE exercise_slots SET targetRpe = :rpe WHERE id = :slotId")
    suspend fun updateSlotRpeDirect(slotId: Long, rpe: Float?)

    @Query("UPDATE exercise_slots SET targetReps = :reps WHERE id = :slotId")
    suspend fun updateSlotRepsDirect(slotId: Long, reps: Int)

    @Query("UPDATE exercise_slots SET targetSets = :sets WHERE id = :slotId")
    suspend fun updateSlotSetsDirect(slotId: Long, sets: Int)

    @Query("UPDATE exercise_slots SET exerciseId = :exerciseId WHERE id = :slotId")
    suspend fun updateSlotExerciseIdDirect(slotId: Long, exerciseId: Long)

    @Deprecated("Død DAO-metode (HYG-02). Beholdt midlertidigt for bagudkompatibilitet.")
    suspend fun updateActiveProgramSlotWeightByExerciseId(exerciseId: Long, weight: Double?) {}

    @Deprecated("Død DAO-metode (HYG-02). Beholdt midlertidigt for bagudkompatibilitet.")
    suspend fun getActiveProgramSlotsForExercise(exerciseId: Long): List<ExerciseSlot> = emptyList()

    @Query("SELECT * FROM exercise_slots WHERE id = :slotId")
    suspend fun getSlotById(slotId: Long): ExerciseSlot?

    @Query("""
    UPDATE exercise_slots
    SET targetWeight = :weight, targetRpe = :rpe, targetReps = :reps,
        targetSets = :sets, exerciseId = :restoredExerciseId
    WHERE id = :id
    """)
    suspend fun restoreSlotTargets(
        id: Long,
        weight: Double?,
        rpe: Float?,
        reps: Int,
        sets: Int,
        restoredExerciseId: Long
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<ExerciseSlot>): List<Long>
}
