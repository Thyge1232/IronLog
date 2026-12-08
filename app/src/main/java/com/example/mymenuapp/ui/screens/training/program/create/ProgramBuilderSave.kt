package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.ProgramRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

internal data class SaveOutcome(
    val programId: Long,
    val dayIdMap: Map<Long, Long>,
    val slotIdMap: Map<Long, Long>,
    val savedWeightsByUiKey: Map<Long, Double?> = emptyMap()
)

// ─── SAVE (database half) ───────────────────────────────────────────────
internal class ProgramBuilderSaver(
    private val json: Json,
    private val repository: ProgramRepository,
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
) {
    /** Database half of a save; the caller applies the ids on main. */
    suspend fun writeProgram(): SaveOutcome? {
        val stateAtSave = uiState.value
        val storedId = stateAtSave.originalProgramId ?: stateAtSave.draftProgramId

        val daysWithSlots = stateAtSave.days.mapIndexed { index, dayDraft ->
            val dayIdToSave = if (dayDraft.id < 0) 0L else dayDraft.id
            WorkoutDayTemplate(
                id = dayIdToSave,
                programId = storedId ?: 0L,
                name = dayDraft.name,
                orderIndex = index,
                isRestDay = dayDraft.isRestDay
            ) to dayDraft.exercises.mapIndexed { slotIndex, exDraft ->
                exDraft.toExerciseSlot(
                    json, slotIndex, stateAtSave.blockType, stateAtSave.weekInBlock
                )
            }
        }

        val existingProgram = storedId?.let { repository.getProgramById(it) }

        val program = ProgramTemplate(
            id = storedId ?: 0L,
            name = stateAtSave.programName.ifBlank { UNTITLED_PROGRAM_NAME },
            isDraft = false,
            isActive = existingProgram?.isActive ?: stateAtSave.originalIsActive,
            currentWeek = stateAtSave.currentWeek,
            weekInBlock = stateAtSave.weekInBlock,
            blockType = stateAtSave.blockType.name,
            progressionScheme = stateAtSave.progressionScheme,
            autoSyncTargets = stateAtSave.autoSyncTargets,
            restDaysPerRotation = stateAtSave.restDaysPerRotation
        )

        val saved = withContext(NonCancellable) {
            repository.saveFullProgram(program, daysWithSlots)?.also { result ->
                uiState.update { current ->
                    if (current.originalProgramId == null) {
                        current.copy(originalProgramId = result.first, draftProgramId = null)
                    } else current
                }
            }
        } ?: return null

        val dayIdMap = mutableMapOf<Long, Long>()
        val slotIdMap = mutableMapOf<Long, Long>()
        val savedWeightsByUiKey = mutableMapOf<Long, Double?>()

        stateAtSave.days.forEachIndexed { dIndex, draftDay ->
            val realDayId = saved.second[dIndex].first
            if (realDayId > 0 && draftDay.id != realDayId) dayIdMap[draftDay.id] = realDayId

            draftDay.exercises.forEachIndexed { sIndex, draftSlot ->
                val realSlotId = saved.second[dIndex].second.getOrNull(sIndex) ?: 0L
                if (realSlotId > 0 && draftSlot.id != realSlotId) slotIdMap[draftSlot.id] = realSlotId
                savedWeightsByUiKey[draftSlot.uiKey] = draftSlot.weight.toDoubleOrNull()
            }
        }

        return SaveOutcome(saved.first, dayIdMap, slotIdMap, savedWeightsByUiKey)
    }
}

internal fun remapDays(
    days: List<WorkoutDayDraft>,
    dayIdMap: Map<Long, Long>,
    slotIdMap: Map<Long, Long>
) = days.map { day ->
    day.copy(
        id = dayIdMap[day.id] ?: day.id,
        exercises = day.exercises.map { slot ->
            slot.copy(id = slotIdMap[slot.id] ?: slot.id)
        }.toImmutableList()
    )
}.toImmutableList()

internal fun applySavedWeights(
    days: List<WorkoutDayDraft>,
    savedWeightsByUiKey: Map<Long, Double?>
) = days.map { day ->
    day.copy(
        exercises = day.exercises.map { slot ->
            if (slot.uiKey !in savedWeightsByUiKey) {
                slot
            } else {
                val writtenWeight = savedWeightsByUiKey[slot.uiKey]
                if (isSameTargetWeight(writtenWeight, slot.loadedTargetWeight)) {
                    slot
                } else {
                    slot.copy(
                        previousTargetWeight = null,
                        loadedTargetWeight = writtenWeight
                    )
                }
            }
        }.toImmutableList()
    )
}.toImmutableList()

internal fun ActiveInputTarget.remapped(dayIdMap: Map<Long, Long>, slotIdMap: Map<Long, Long>) =
    copy(dayId = dayIdMap[dayId] ?: dayId, slotId = slotIdMap[slotId] ?: slotId)
