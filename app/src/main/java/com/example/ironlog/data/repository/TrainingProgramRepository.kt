package com.example.ironlog.data.repository

import com.example.ironlog.data.local.ProgramDao
import com.example.ironlog.data.models.Exercise
import com.example.ironlog.data.models.ProgramTemplate
import com.example.ironlog.data.models.WorkoutDayTemplate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class TrainingProgramRepository @Inject constructor(
    private val programDao: ProgramDao,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {

    fun getActiveProgramFlow(): Flow<ProgramTemplate?> =
        programDao.getActiveProgramFlow().distinctUntilChanged()

    suspend fun getAllPrograms(): List<ProgramTemplate> =
        programDao.getAllPrograms().first()

    fun getAllProgramsDaySummary(): Flow<List<ProgramDao.ProgramSummary>> =
        programDao.getAllProgramsDaySummary().distinctUntilChanged()


    fun getDaysWithSlotsForProgram(programId: Long): Flow<List<ProgramDao.WorkoutDayWithSlots>> =
        programDao.getDaysWithSlotsForProgram(programId).distinctUntilChanged()

    fun getWorkoutDaysForProgram(programId: Long): Flow<List<WorkoutDayTemplate>> =
        programDao.getDaysForProgram(programId).distinctUntilChanged()


    suspend fun activateProgram(programId: Long) =
        programDao.activateProgram(programId)

    suspend fun deleteProgram(programId: Long) {
        programDao.deleteProgramById(programId)
    }

    // Same style as activateProgram/deleteProgram above: suspend DAO calls run on Room's executor, so no withContext wrapper is needed.
    suspend fun renameProgram(programId: Long, name: String) {
        programDao.renameProgram(programId, name)
    }


    suspend fun getExercise(exerciseId: Long): Exercise? =
        withContext(ioDispatcher) {
            programDao.getExerciseById(exerciseId)
        }




}