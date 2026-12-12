package com.example.mymenuapp.data.repository

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.BlockWeekSync
import com.example.mymenuapp.domain.PostPeakStraightSetReset
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.ResetSlotAdjustment
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.StarterSplits
import com.example.mymenuapp.domain.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class ProgramRepository @Inject constructor(
    private val programDao: ProgramDao,
    private val workoutDao: WorkoutDao,
    private val db: AppDatabase,
    @Named("ironlog_json") private val json: Json,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = System.currentTimeMillis()
    },
    private val exerciseDao: ExerciseDao = db.exerciseDao()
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
                val oldReps = programDao.getDaysWithSlotsForProgramSync(storedId)
                    .flatMap { it.slots }
                    .associate { it.id to it.targetReps }
                val saved = programDao.updateFullProgram(
                    program.copy(createdAt = stored.createdAt),
                    daysWithSlots
                )
                val now = timeSource.wallClockMs()
                // The last session's carried-over reps would otherwise outrank the edited slot.
                daysWithSlots.forEach { (day, slots) ->
                    slots.filter { it.id > 0 && oldReps[it.id]?.let { r -> r != it.targetReps } == true }
                        .forEach { workoutDao.clearNextSessionTargetReps(day.id, it.exerciseId, now) }
                }
                if (program.isActive) {
                    val daysForSync = saved.mapIndexed { index, (dayId, _) ->
                        dayId to daysWithSlots[index].second
                    }
                    syncOpenPlannedExercisesForDays(daysForSync)
                }
                storedId to saved
            } else {
                insertProgram(program, daysWithSlots)
            }
        }
    }

    private suspend fun insertProgram(
        program: ProgramTemplate,
        daysWithSlots: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>
    ): Pair<Long, List<Pair<Long, List<Long>>>> {
        if (program.isActive) {
            programDao.clearAllActive()
        }
        val programId = programDao.insertProgram(program.copy(id = 0))
        val dayIds = daysWithSlots.map { (day, slots) ->
            val dayId = programDao.insertDay(day.copy(id = 0, programId = programId))
            val slotIds = if (slots.isEmpty()) emptyList()
            else programDao.insertSlots(slots.map { it.copy(id = 0, workoutDayId = dayId) })
            dayId to slotIds
        }
        if (program.isActive) {
            val daysForSync = dayIds.mapIndexed { index, (dayId, _) ->
                dayId to daysWithSlots[index].second
            }
            syncOpenPlannedExercisesForDays(daysForSync)
        }
        return programId to dayIds
    }

    private suspend fun syncOpenPlannedExercisesForDays(
        daysWithSlots: List<Pair<Long, List<ExerciseSlot>>>
    ) {
        val now = timeSource.wallClockMs()
        daysWithSlots.forEach { (dayId, slots) ->
            slots.forEach { slot ->
                val rpe = slot.targetRpe ?: 8.0f
                workoutDao.updateOpenPlannedExerciseForWeek(
                    exerciseId = slot.exerciseId,
                    dayId = dayId,
                    sets = slot.targetSets,
                    rpe = rpe,
                    json = slot.progressionStrategyJson,
                    now = now
                )
                workoutDao.getOpenPlannedExercisesForExerciseAndDay(slot.exerciseId, dayId)
                    .forEach { openExercise ->
                        workoutDao.updateOpenSetInputsWeightAndRepsByPlannedExerciseId(
                            plannedExerciseId = openExercise.id,
                            weight = null,
                            reps = null,
                            rpe = rpe,
                            now = now
                        )
                    }
            }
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

    /** Moves the program to [blockType] week [weekInBlock] without changing straight-set weights. */
    suspend fun advanceProgramToWeek(
        program: ProgramTemplate,
        blockType: BlockType,
        weekInBlock: Int,
        currentWeek: Int
    ) {
        advanceProgramToWeekWithReset(
            program = program,
            blockType = blockType,
            weekInBlock = weekInBlock,
            currentWeek = currentWeek,
            dropPct = 0
        )
    }

    /** Moves the program to [blockType] week [weekInBlock]; applies or undoes post-Peak straight-set resets atomically. */
    suspend fun advanceProgramToWeekWithReset(
        program: ProgramTemplate,
        blockType: BlockType,
        weekInBlock: Int,
        currentWeek: Int,
        dropPct: Int = 0,
        restoreSlotWeights: List<ResetSlotAdjustment> = emptyList()
    ): List<ResetSlotAdjustment> = withContext(ioDispatcher) {
        db.withTransaction {
            val previousBlock = BlockType.fromString(program.blockType)
            programDao.advanceProgramToWeek(
                id = program.id,
                blockType = blockType.name,
                weekInBlock = weekInBlock,
                currentWeek = currentWeek
            )
            val config = blockType.weekConfig(weekInBlock)
            val updatedDaysWithSlots = mutableListOf<Pair<Long, List<ExerciseSlot>>>()
            val allUpdatedSlots = mutableListOf<ExerciseSlot>()
            val allSlots = mutableListOf<ExerciseSlot>()

            programDao.getDaysWithSlotsForProgramSync(program.id).forEach { (day, slots) ->
                allSlots.addAll(slots)
                val blockDefaultSlots = slots
                    .filter {
                        ProgressionPreset.fromStored(it.progressionPreset) ==
                            ProgressionPreset.BLOCK_DEFAULT
                    }
                    .map { slot ->
                        val targets = BlockWeekSync.targetsFor(
                            currentSets = slot.targetSets,
                            currentStrategyJson = slot.progressionStrategyJson,
                            targetReps = slot.targetReps,
                            config = config,
                            json = json
                        )
                        slot.copy(
                            targetSets = targets.targetSets,
                            targetRpe = targets.targetRpe,
                            progressionStrategyJson = targets.strategyJson
                        )
                    }
                allUpdatedSlots.addAll(blockDefaultSlots)
                updatedDaysWithSlots.add(day.id to blockDefaultSlots)
            }
            if (allUpdatedSlots.isNotEmpty()) {
                programDao.updateSlots(allUpdatedSlots)
            }
            syncOpenPlannedExercisesForDays(updatedDaysWithSlots)

            if (restoreSlotWeights.isNotEmpty()) {
                restoreSlotWeights.forEach { adj ->
                    programDao.updateSlotWeightDirect(adj.slotId, adj.oldWeight)
                }
                return@withTransaction emptyList()
            }

            val adjustments = PostPeakStraightSetReset.computeAdjustments(
                previousBlock = previousBlock,
                newBlock = blockType,
                dropPct = dropPct,
                slots = allSlots.map { slot ->
                    val incrementKg = ProgressionStrategyParser.smallestIncrementKg(
                        ProgressionStrategyParser.parseOrNull(slot.progressionStrategyJson, json)
                    )?.toDouble() ?: 2.5
                    PostPeakStraightSetReset.SlotWeightInput(
                        slotId = slot.id,
                        preset = ProgressionPreset.fromStored(slot.progressionPreset),
                        targetWeight = slot.targetWeight,
                        incrementKg = incrementKg
                    )
                }
            )
            adjustments.forEach { adj ->
                programDao.updateSlotWeightDirect(adj.slotId, adj.newWeight)
            }
            adjustments
        }
    }

    suspend fun getSlotsForDay(dayId: Long): List<ExerciseSlot> =
        withContext(ioDispatcher) {
            programDao.getSlotsForDaySync(dayId)
        }

    /** Clones the program, its days, and its exercise slots in one transaction as an inactive copy. */
    suspend fun duplicateProgram(programId: Long): Long? = withContext(ioDispatcher) {
        db.withTransaction {
            val original = programDao.getProgramById(programId) ?: return@withTransaction null
            val daysWithSlots = programDao.getDaysWithSlotsForProgramSync(programId)
                .sortedBy { it.day.orderIndex }
            val baseName = original.name.ifBlank { "Untitled program" }
            val newProgramId = programDao.insertProgram(
                original.copy(
                    id = 0L,
                    name = "$baseName (Copy)",
                    isActive = false,
                    isDraft = false,
                    createdAt = timeSource.wallClockMs()
                )
            )
            daysWithSlots.forEachIndexed { dayIndex, (day, slots) ->
                val newDayId = programDao.insertDay(
                    day.copy(
                        id = 0L,
                        programId = newProgramId,
                        orderIndex = dayIndex
                    )
                )
                if (slots.isNotEmpty()) {
                    val copiedSlots = slots.sortedBy { it.orderIndex }.mapIndexed { slotIndex, slot ->
                        slot.copy(
                            id = 0L,
                            workoutDayId = newDayId,
                            orderIndex = slotIndex,
                            previousTargetWeight = null
                        )
                    }
                    programDao.insertSlots(copiedSlots)
                }
            }
            newProgramId
        }
    }

    /** Creates and persists a starter split by matching seeded/existing exercises by name. */
    suspend fun createProgramFromStarterSplit(
        splitId: StarterSplitId,
        activate: Boolean = true,
        blockType: BlockType = BlockType.ACCUMULATION,
        weekInBlock: Int = 1
    ): Long = withContext(ioDispatcher) {
        db.withTransaction {
            val spec = StarterSplits.byId(splitId)
            val safeWeek = weekInBlock.coerceIn(1, blockType.maxWeeks)
            val exercises = exerciseDao.getAllExercises().first()
            val resolvedDays = StarterSplits.resolveSplitDays(
                spec = spec,
                exercises = exercises,
                nameOf = { it.name },
                incrementOf = { it.preferredIncrementKg },
                isUnbranded = { it.brand == null },
                idOf = { it.id },
                blockType = blockType,
                weekInBlock = safeWeek
            )
            val program = ProgramTemplate(
                name = spec.programName,
                isActive = activate,
                isDraft = false,
                blockType = blockType.name,
                weekInBlock = safeWeek,
                currentWeek = 1,
                progressionScheme = "RPE-based",
                createdAt = timeSource.wallClockMs(),
                restDaysPerRotation = -1
            )
            val daysWithSlots = resolvedDays.mapIndexed { dayIndex, day ->
                val dayTemplate = WorkoutDayTemplate(
                    programId = 0L,
                    name = day.name,
                    orderIndex = dayIndex,
                    isRestDay = false
                )
                val slots = day.slots.mapIndexed { slotIndex, slot ->
                    ExerciseSlot(
                        workoutDayId = 0L,
                        exerciseId = slot.exercise.id,
                        orderIndex = slotIndex,
                        targetSets = slot.resolvedTargetSets,
                        targetReps = slot.targetReps,
                        targetRpe = slot.strategy.targetRpe,
                        progressionStrategyJson = json.encodeToString(
                            ProgressionStrategy.serializer(),
                            slot.strategy
                        ),
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                    )
                }
                dayTemplate to slots
            }
            insertProgram(program, daysWithSlots).first
        }
    }
}
