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

    /** Null when the program row was deleted; the caller must stop saving rather than create a copy (#78). */
    suspend fun saveFullProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): Pair<Long, List<Pair<Long, List<Long>>>>? = withContext(ioDispatcher) {
        db.withTransaction {
            val storedId = program.id.takeIf { it > 0 }
            if (storedId != null) {
                // createdAt is the list's sort key; a save must not reorder the program.
                val stored = programDao.getProgramById(storedId) ?: return@withTransaction null
                storedId to programDao.updateFullProgram(
                    program.copy(createdAt = stored.createdAt),
                    daysWithSlots
                )
            } else {
                insertProgram(program, daysWithSlots)
            }
        }
    }

    private suspend fun insertProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): Pair<Long, List<Pair<Long, List<Long>>>> {
        val programId = programDao.insertProgram(program.copy(id = 0))
        val dayIds = daysWithSlots.map { (day, slots) ->
            val dayId = programDao.insertDay(day.copy(id = 0, programId = programId))
            val slotIds = if (slots.isEmpty()) emptyList()
            else programDao.insertSlots(slots.map { it.copy(id = 0, workoutDayId = dayId) })
            dayId to slotIds
        }
        return programId to dayIds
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