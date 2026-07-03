package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgramRepository @Inject constructor(
    private val programDao: ProgramDao
) {
    val allPrograms: Flow<List<ProgramTemplate>> = programDao.getAllPrograms()


    // Vi retter funktionen til kun at tage imod programmet og det samlede map
    suspend fun saveFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>  // ✅ KORREKT TYPE
    ): Long {
        return programDao.saveFullProgram(program, daysWithSlots)


    }

    suspend fun getProgramById(id: Long): ProgramTemplate? =
        programDao.getProgramById(id)

    suspend fun updateProgram(program: ProgramTemplate) {
        programDao.updateProgram(program)
    }



    suspend fun getSlotsForDay(dayId: Long): List<ExerciseSlot> =
        withContext(Dispatchers.IO) {
            programDao.getSlotsForDaySync(dayId) // Bruger din eksisterende DAO-metode
        }

    suspend fun updateAutoSyncToggle(programId: Long, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            programDao.updateAutoSyncToggleDirect(programId, enabled)
        }

    }


}