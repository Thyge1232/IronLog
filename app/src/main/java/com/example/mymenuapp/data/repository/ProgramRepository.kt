// File: app/src/main/java/com/example/mymenuapp/data/repository/ProgramRepository.kt

package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class ProgramRepository @Inject constructor(
    private val programDao: ProgramDao,
    private val db: AppDatabase,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
    val allPrograms: Flow<List<ProgramTemplate>> = programDao.getAllPrograms()

    suspend fun saveFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): Pair<Long, List<Pair<Long, List<Long>>>> = withContext(ioDispatcher) {
        db.withTransaction {
            val programId = programDao.insertProgram(program)

            if (program.id > 0) {
                programDao.deleteDaysByProgramId(programId)
            }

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
        withContext(ioDispatcher) {
            programDao.getProgramById(id)
        }

    suspend fun updateProgram(program: ProgramTemplate) {
        withContext(ioDispatcher) {
            programDao.updateProgram(program)
        }
    }

    suspend fun getSlotsForDay(dayId: Long): List<ExerciseSlot> =
        withContext(ioDispatcher) {
            programDao.getSlotsForDaySync(dayId)
        }

}