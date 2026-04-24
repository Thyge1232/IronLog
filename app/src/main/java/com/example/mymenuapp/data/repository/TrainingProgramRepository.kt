package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrainingProgramRepository @Inject constructor(

    private val programDao: ProgramDao,
) {

    fun getActiveProgramFlow(): Flow<ProgramTemplate?> = programDao.getActiveProgramFlow()

    suspend fun getAllPrograms(): List<ProgramTemplate> =
        programDao.getAllPrograms().first()
    fun getAllProgramsWithCount(): Flow<List<ProgramDao.ProgramWithCount>> =
        programDao.getAllProgramsWithCount()

    fun getAllProgramsDaySummary(): Flow<List<ProgramDao.ProgramSummary>> =
        programDao.getAllProgramsDaySummary()


    fun getDaysWithSlotsForProgram(programId: Long): Flow<List<ProgramDao.WorkoutDayWithSlots>> =
        programDao.getDaysWithSlotsForProgram(programId)

    fun getWorkoutDaysForProgram(programId: Long): Flow<List<WorkoutDayTemplate>> =
        programDao.getDaysForProgram(programId)


    suspend fun activateProgram(programId: Long) =
        programDao.activateProgram(programId)

    suspend fun getFirstProgram(): ProgramTemplate? {
        val programs = programDao.getAllPrograms().first()
        return programs.firstOrNull { it.isActive } ?: programs.firstOrNull()
    }
    suspend fun deleteProgram(programId: Long) {
        programDao.deleteProgramById(programId)
    }


    suspend fun getExercise(exerciseId: Long): Exercise? =
        withContext(Dispatchers.IO) {
            programDao.getExerciseById(exerciseId)
        }




}