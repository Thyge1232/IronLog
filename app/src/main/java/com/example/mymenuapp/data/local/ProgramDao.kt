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
    // I ProgramDao.kt


    @Query("SELECT * FROM program_templates WHERE isActive = 1 LIMIT 1")
    fun getActiveProgramFlow(): Flow<ProgramTemplate?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgram(program: ProgramTemplate): Long

    @Query("UPDATE program_templates SET weekInBlock = :week WHERE id = :programId")
    suspend fun updateWeekInBlock(programId: Long, week: Int)

    @Query("UPDATE program_templates SET blockType = :blockType WHERE id = :programId")
    suspend fun updateProgramBlockType(programId: Long, blockType: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutDay(day: WorkoutDayTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutDays(days: List<WorkoutDayTemplate>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseSlots(slots: List<ExerciseSlot>)

    // I ProgramDao.kt
    data class ProgramSummary(
        @Embedded val program: ProgramTemplate,
        val dayNames: String?,
        val daysCount: Int,                // COUNT(DISTINCT workout_day_templates.id) — SSOT dag-antal
        val exerciseCount: Int,            // COUNT exercise_slots pr. program (via day)
        val lastTrainedDate: LocalDate?    // MAX(planned_workouts.scheduledDate) WHERE isCompleted=1; null = aldrig kørt
    )
    @Query("""
    SELECT 
        pt.*,
        GROUP_CONCAT(wdt.name, ', ') as dayNames,
        COUNT(DISTINCT wdt.id) as daysCount,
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
    LEFT JOIN workout_day_templates wdt ON pt.id = wdt.programId
    WHERE pt.isDraft = 0
    GROUP BY pt.id
    ORDER BY pt.isActive DESC, pt.name ASC
""")
    fun getAllProgramsDaySummary(): Flow<List<ProgramSummary>>

    @Transaction
    @Query("SELECT * FROM workout_day_templates WHERE id = :dayId")
    suspend fun getWorkoutDayWithSlotsSync(dayId: Long): WorkoutDayWithSlots

    // Hjælpe-metode hvis vi kun skal bruge slots (bruges i import-motoren)
    @Query("SELECT * FROM exercise_slots WHERE workoutDayId = :dayId ORDER BY orderIndex ASC")
    suspend fun getSlotsForDaySync(dayId: Long): List<ExerciseSlot>



    @Transaction
    suspend fun saveFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): Long {
        // 1. Indsæt program (genererer ID hvis nyt)
        val programId = insertProgram(program)

        // 2. 🔥 DRÆB ZOMBIES MANUELT: Slet alle gamle dage for dette program.
        // (Hvis slots har CASCADE til days, slettes de automatisk her.
        // Hvis IKKE, skal du også lave en deleteExerciseSlotsByDayId).
        deleteDaysByProgramId(programId)

        // 3. Indsæt friske data
        daysWithSlots.forEach { (dayTemplate, slots) ->
            val dayId = insertWorkoutDay(dayTemplate.copy(id = 0, programId = programId))
            val slotsWithCorrectId = slots.map { it.copy(id = 0, workoutDayId = dayId) }
            insertExerciseSlots(slotsWithCorrectId)
        }
        return programId
    }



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

    @Query("UPDATE program_templates SET isActive = 1 WHERE id = :programId")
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

    data class ProgramWithCount(
        @Embedded val program: ProgramTemplate,
        val dayCount: Int
    )

    @Query("""
        SELECT *, 
        (SELECT COUNT(*) FROM workout_day_templates WHERE programId = program_templates.id) as dayCount 
        FROM program_templates 
        WHERE isDraft = 0 
        ORDER BY createdAt DESC
    """)
    fun getAllProgramsWithCount(): Flow<List<ProgramWithCount>>


    @Update
    suspend fun updateProgram(program: ProgramTemplate)

    @Query("DELETE FROM workout_day_templates WHERE programId = :programId")
    suspend fun deleteDaysForProgram(programId: Long)

    @Insert
    suspend fun insertDay(day: WorkoutDayTemplate): Long

    @Insert
    suspend fun insertSlot(slot: ExerciseSlot)

    // Tilføj disse to hjælpefunktioner til DAO'en for at hente data synkront i transaktionen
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

    // DEN NYE DIFF-ENGINE (Overskriv den gamle updateFullProgram)
    @Transaction
    suspend fun updateFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ) {
        updateProgram(program)

        val currentDays = getDaysForProgramSync(program.id)
        val currentDayIds = currentDays.map { it.id }.toSet()

        val incomingDayIds = daysWithSlots.map { it.first.id }.filter { it > 0 }.toSet()

        val daysToDelete = currentDayIds - incomingDayIds
        daysToDelete.forEach { deleteDayById(it) }

        daysWithSlots.forEachIndexed { dayIndex, (dayTemplate, slots) ->
            val dayIdToUse = if (dayTemplate.id > 0) {
                // Findes allerede -> Opdater
                updateDay(dayTemplate.copy(programId = program.id, orderIndex = dayIndex))
                dayTemplate.id
            } else {
                insertDay(dayTemplate.copy(id = 0, programId = program.id, orderIndex = dayIndex))
            }

            val currentSlots = getSlotsForDaySync(dayIdToUse)
            val currentSlotIds = currentSlots.map { it.id }.toSet()
            val incomingSlotIds = slots.map { it.id }.filter { it > 0 }.toSet()

            val slotsToDelete = currentSlotIds - incomingSlotIds
            slotsToDelete.forEach { deleteSlotById(it) }

            slots.forEachIndexed { slotIndex, slot ->
                if (slot.id > 0) {
                    updateSlot(slot.copy(workoutDayId = dayIdToUse, orderIndex = slotIndex))
                } else {
                    insertSlot(slot.copy(id = 0, workoutDayId = dayIdToUse, orderIndex = slotIndex))
                }
            }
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

// ═══════════════════════════════════════════════════════════
    // AUTO-SYNC TARGETS (Optimerede direkte UPDATE queries)
    // ═══════════════════════════════════════════════════════════

    @Query("UPDATE exercise_slots SET targetWeight = :weight WHERE id = :slotId")
    suspend fun updateSlotWeightDirect(slotId: Long, weight: Double?)

    @Query("UPDATE exercise_slots SET targetRpe = :rpe WHERE id = :slotId")
    suspend fun updateSlotRpeDirect(slotId: Long, rpe: Float?)

    @Query("UPDATE exercise_slots SET targetReps = :reps WHERE id = :slotId")
    suspend fun updateSlotRepsDirect(slotId: Long, reps: Int)

    @Query("UPDATE exercise_slots SET targetSets = :sets WHERE id = :slotId")
    suspend fun updateSlotSetsDirect(slotId: Long, sets: Int)

    @Query("UPDATE exercise_slots SET exerciseId = :exerciseId WHERE id = :slotId")
    suspend fun updateSlotExerciseIdDirect(slotId: Long, exerciseId: Long)

    @Query("""
    UPDATE exercise_slots SET targetWeight = :weight
    WHERE exerciseId = :exerciseId
    AND workoutDayId IN (
        SELECT wdt.id FROM workout_day_templates wdt
        JOIN program_templates pt ON pt.id = wdt.programId
        WHERE pt.isActive = 1
    )
    """)
    suspend fun updateActiveProgramSlotWeightByExerciseId(exerciseId: Long, weight: Double?)

    @Query("""
    UPDATE exercise_slots SET targetRpe = :rpe
    WHERE exerciseId = :exerciseId
    AND workoutDayId IN (
        SELECT wdt.id FROM workout_day_templates wdt
        JOIN program_templates pt ON pt.id = wdt.programId
        WHERE pt.isActive = 1
    )
    """)
    suspend fun updateActiveProgramSlotRpeByExerciseId(exerciseId: Long, rpe: Float?)

    @Query("""
    UPDATE exercise_slots SET targetReps = :reps
    WHERE exerciseId = :exerciseId
    AND workoutDayId IN (
        SELECT wdt.id FROM workout_day_templates wdt
        JOIN program_templates pt ON pt.id = wdt.programId
        WHERE pt.isActive = 1
    )
    """)
    suspend fun updateActiveProgramSlotRepsByExerciseId(exerciseId: Long, reps: Int)

    @Query("""
    SELECT * FROM exercise_slots
    WHERE exerciseId = :exerciseId
    AND workoutDayId IN (
        SELECT wdt.id FROM workout_day_templates wdt
        JOIN program_templates pt ON pt.id = wdt.programId
        WHERE pt.isActive = 1
    )
    """)
    suspend fun getActiveProgramSlotsForExercise(exerciseId: Long): List<ExerciseSlot>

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

    @Query("UPDATE program_templates SET auto_sync_targets = :enabled WHERE id = :programId")
    suspend fun updateAutoSyncToggleDirect(programId: Long, enabled: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<ExerciseSlot>): List<Long>

    @Query("DELETE FROM workout_day_templates WHERE programId = :programId")
    suspend fun deleteDaysByProgramId(programId: Long)

}

