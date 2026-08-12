package com.example.mymenuapp.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named

/**
 * Everything the settings screen shows, in one snapshot.
 *
 * [effectiveTargets] is what this week actually asks for — the baseline scaled by the active
 * block — and is shown beside the baseline rather than instead of it. The editor edits the
 * baseline; showing only the scaled figure is what made a saved target of 10 read as "Quads 10"
 * against a default of 14 and sent a whole session down the wrong path (CLAUDE.md rule 20).
 */
data class SettingsUiState(
    val barbellWeight: Double = 20.0,
    val restTimerSeconds: Int = 180,
    val isTimerSoundEnabled: Boolean = true,
    val hiddenMuscles: ImmutableSet<MuscleGroup> = persistentSetOf(),
    val targetBaselines: ImmutableMap<MuscleGroup, Int> = persistentMapOf(),
    val effectiveTargets: ImmutableMap<MuscleGroup, Int> = persistentMapOf(),
    val activeBlock: BlockType? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    programRepository: TrainingProgramRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        userPrefsRepository.userPreferencesFlow,
        targetRepository.getAllTargetsFlow(),
        programRepository.getActiveProgramFlow()
    ) { prefs, baselines, program ->
        // The active program stores its block as a string; an unparseable one means no block
        // rather than a crash, and then the multiplier is 1.0 and baseline == effective.
        val block = program?.blockType?.let { runCatching { BlockType.valueOf(it) }.getOrNull() }
        val multiplier = block?.weekConfig(program.weekInBlock)?.volumeMultiplier

        SettingsUiState(
            barbellWeight = prefs.barbellWeight,
            restTimerSeconds = prefs.restTimerSeconds,
            isTimerSoundEnabled = prefs.isTimerSoundEnabled,
            hiddenMuscles = prefs.hiddenMuscleGroups.toImmutableSet(),
            targetBaselines = baselines.toImmutableMap(),
            effectiveTargets = MuscleGroup.entries.associateWith {
                computeEffectiveTarget(it, baselines[it], multiplier)
            }.toImmutableMap(),
            activeBlock = block
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setBarbellWeight(kg: Double) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setBarbellWeight(kg) }
    }

    fun setRestTimerSeconds(seconds: Int) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setRestTimerSeconds(seconds) }
    }

    fun setTimerSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setTimerSoundEnabled(enabled) }
    }

    fun saveTargets(targets: Map<MuscleGroup, Int>) = viewModelScope.launch {
        withContext(ioDispatcher) { targetRepository.saveTargets(targets) }
    }

    fun toggleMuscleVisibility(muscle: MuscleGroup) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }
}
