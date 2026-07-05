// File: app/src/main/java/com/example/mymenuapp/data/repository/ProgramRepository.kt

package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgramRepository @Inject constructor(
    private val programDao: ProgramDao,
    private val db: AppDatabase // ✅ INJECTER AppDatabase for withTransaction
) {
    val allPrograms: Flow<List<ProgramTemplate>> = programDao.getAllPrograms()

    // Vi retter funktionen til at returnere de genererede ID'er race-frit
    suspend fun saveFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): Pair<Long, List<Pair<Long, List<Long>>>> = withContext(Dispatchers.IO) {
        db.withTransaction {
            // 1. Upsert program (Brug @Insert(onConflict = REPLACE) i ProgramDao)
            val programId = programDao.insertProgram(program)

            // 2. Slet gamle dage/slots (hvis det rediteres et eksisterende program)
            if (program.id > 0) {
                programDao.deleteDaysByProgramId(programId)
            }

            // 3. Insert dage og slots, saml ID'er
            val resultIds = daysWithSlots.map { (day, slots) ->
                val dayId = programDao.insertDay(day.copy(programId = programId))
                val slotIds = if (slots.isEmpty()) emptyList()
                else programDao.insertSlots(slots.map { it.copy(workoutDayId = dayId) })

                dayId to slotIds
            }

            programId to resultIds
        }
    }

    suspend fun getProgramById(id: Long): ProgramTemplate? =
        withContext(Dispatchers.IO) {
            programDao.getProgramById(id)
        }

    suspend fun updateProgram(program: ProgramTemplate) {
        withContext(Dispatchers.IO) {
            programDao.updateProgram(program)
        }
    }

    suspend fun getSlotsForDay(dayId: Long): List<ExerciseSlot> =
        withContext(Dispatchers.IO) {
            programDao.getSlotsForDaySync(dayId)
        }

    suspend fun updateAutoSyncToggle(programId: Long, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            programDao.updateAutoSyncToggleDirect(programId, enabled)
        }
    }
}