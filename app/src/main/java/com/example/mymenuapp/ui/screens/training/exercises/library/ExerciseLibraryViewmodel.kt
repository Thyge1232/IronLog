package com.example.mymenuapp.ui.screens.training.exercises.library

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.isRecentExercise
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailState
import com.example.mymenuapp.ui.screens.analytics.buildExerciseDetail
import com.example.mymenuapp.ui.screens.analytics.chartPeriodRange
import com.example.mymenuapp.ui.screens.analytics.nextRotationSlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named

sealed interface ExerciseListItem {
    val sortKey: String

    data class Single(val meta: ExerciseWithMeta) : ExerciseListItem {
        override val sortKey: String get() = meta.exercise.name.lowercase(Locale.ENGLISH)
    }

    data class VariantGroup(
        val groupKey: String,
        val name: String,
        val equipment: EquipmentType?,
        val variants: List<ExerciseWithMeta>
    ) : ExerciseListItem {
        override val sortKey: String get() = name.lowercase(Locale.ENGLISH)
    }
}

/** Netop slettet øvelse; skærmen viser Undo-snackbar, indtil [consumeDeleted] kaldes. */
data class LibraryDeleteRequest(val id: Long, val name: String)

/** Bundarket viser de samme 12 uger som Progress' standardvalg, så e1RM-tallene kan sammenlignes. */
internal val LibraryDetailPeriod = ChartPeriod.LAST_12_WEEKS

data class ExerciseLibraryUiState(
    val groupedExercises: Map<MuscleGroup, List<ExerciseListItem>> = emptyMap(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    /** Set when the library could not be read at all. Distinct from an empty result. */
    val loadFailed: Boolean = false,
    val filterMuscle: MuscleGroup? = null,
    val filterEquipmentType: EquipmentType? = null,
    val filterFavoritesOnly: Boolean = false,
    val filterRecentOnly: Boolean = false,
    val favoriteIds: Set<Long> = emptySet(),
    /** Bedste e1RM over alle pålidelige sæt (all-time) inden for [OneRMCalculator]s reps-loft. */
    val e1RmByExerciseId: Map<Long, Double> = emptyMap(),
    val totalExerciseCountByMuscle: Map<MuscleGroup, Int> = emptyMap(),
    val brandPickerStartAdding: Boolean = false
)

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val _exercises = MutableStateFlow<List<ExerciseWithMeta>>(emptyList())
    private val _e1RmByExerciseId = MutableStateFlow<Map<Long, Double>>(emptyMap())
    private val _favoriteIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _searchQuery = MutableStateFlow(savedStateHandle.get<String>("search_query") ?: "")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterMuscle = MutableStateFlow<MuscleGroup?>(
        savedStateHandle.get<String>("filter_muscle")?.let { runCatching { MuscleGroup.valueOf(it) }.getOrNull() }
    )
    private val _filterEquipmentType = MutableStateFlow<EquipmentType?>(
        savedStateHandle.get<String>("filter_equipment_type")?.let { runCatching { EquipmentType.valueOf(it) }.getOrNull() }
    )
    private val _filterFavoritesOnly = MutableStateFlow(
        savedStateHandle.get<Boolean>("filter_favorites_only") ?: false
    )
    private val _filterRecentOnly = MutableStateFlow(
        savedStateHandle.get<Boolean>("filter_recent_only") ?: false
    )
    private val _loadFailed = MutableStateFlow(false)

    private val _selectionMode = MutableStateFlow(
        savedStateHandle.get<Boolean>("selection_mode") ?: false
    )
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(
        savedStateHandle.get<LongArray>("selected_ids")?.toSet() ?: emptySet()
    )
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _deletedExercise = MutableStateFlow<LibraryDeleteRequest?>(null)
    /** Sidst slettede øvelse; skærmen viser Undo-snackbar, indtil [consumeDeleted] kaldes. */
    val deletedExercise: StateFlow<LibraryDeleteRequest?> = _deletedExercise.asStateFlow()

    private val _exerciseDetail = MutableStateFlow<ExerciseDetailState?>(null)
    val exerciseDetail: StateFlow<ExerciseDetailState?> = _exerciseDetail.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _hasInitialLoadCompleted = MutableStateFlow(false)
    private val _activeBrandPickerGroup = MutableStateFlow<ExerciseListItem.VariantGroup?>(null)
    val activeBrandPickerGroup: StateFlow<ExerciseListItem.VariantGroup?> = _activeBrandPickerGroup.asStateFlow()
    private val _brandPickerStartAdding = MutableStateFlow(false)

    private var observeExercisesJob: Job? = null
    private var brandE1rmJob: Job? = null
    private var exerciseDetailJob: Job? = null

    init {
        viewModelScope.launch {
            userPrefsRepository.getFavoriteExerciseIds().collect { _favoriteIds.value = it }
        }
        viewModelScope.launch {
            savedStateHandle.getStateFlow<Long?>("created_exercise_id", null)
                .collect { createdId ->
                    if (createdId != null) {
                        onCreatedExerciseResult(createdId)
                        savedStateHandle.remove<Long>("created_exercise_id")
                    }
                }
        }
        loadExercises()
    }

    // Hver collect genudsender hele biblioteket; kaldes også fra fejlflagen.
    fun loadExercises() {
        observeExercisesJob?.cancel()
        observeExercisesJob = viewModelScope.launch(ioDispatcher) {
            exerciseRepository.allExercisesWithPerformance
                .catch { e ->
                    // Flaget skal vende, så skærmen ikke lover en tom, intakt database.
                    Log.e("ExerciseLibrary", "Failed to load exercises", e)
                    _loadFailed.value = true
                    _hasInitialLoadCompleted.value = true
                }
                .collect { exercises ->
                    _exercises.value = exercises
                    _loadFailed.value = false
                    _hasInitialLoadCompleted.value = true
                }
        }
    }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch { userPrefsRepository.toggleFavoriteExercise(id) }
    }

    fun setFavoritesOnlyFilter(enabled: Boolean) {
        savedStateHandle["filter_favorites_only"] = enabled
        _filterFavoritesOnly.value = enabled
    }

    fun setRecentOnlyFilter(enabled: Boolean) {
        savedStateHandle["filter_recent_only"] = enabled
        _filterRecentOnly.value = enabled
    }

    /** Creates a new custom brand variant in [group] directly from the brand picker sheet. */
    fun addBrandToGroup(group: ExerciseListItem.VariantGroup, brandName: String) {
        val trimmed = brandName.trim()
        if (trimmed.isEmpty()) return
        val existing = group.variants.firstOrNull {
            brandDisplayName(it.exercise.brand).equals(brandDisplayName(trimmed), ignoreCase = true)
        }
        if (existing != null) {
            if (_selectionMode.value) {
                updateSelectedIds { it + existing.exercise.id }
            }
            return
        }
        val template = group.variants.firstOrNull()?.exercise ?: return
        val newExercise = template.copy(
            id = 0L,
            brand = trimmed,
            isCustom = true,
            startingWeightKg = 0f,
            notes = null
        )
        viewModelScope.launch(ioDispatcher) {
            try {
                val newId = exerciseRepository.insertOrUpdateExercise(newExercise)
                if (_selectionMode.value) {
                    updateSelectedIds { it + newId }
                }
                val addedMeta = ExerciseWithMeta(
                    exercise = newExercise.copy(id = newId),
                    lastWeight = null,
                    lastReps = null,
                    lastPerformedAt = null
                )
                _activeBrandPickerGroup.update { current ->
                    if (current?.groupKey == group.groupKey) {
                        current.copy(
                            variants = (current.variants + addedMeta)
                                .sortedBy { (it.exercise.brand ?: " ").lowercase(Locale.ENGLISH) }
                        )
                    } else {
                        current
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to add brand", e)
                _errorMessage.value = "Failed to add brand: ${e.message}"
            }
        }
    }

    fun openBrandPicker(group: ExerciseListItem.VariantGroup, startAdding: Boolean = false) {
        _brandPickerStartAdding.value = startAdding
        _activeBrandPickerGroup.value = group
        val ids = group.variants.map { it.exercise.id }.distinct()
        if (ids.isEmpty()) return
        brandE1rmJob?.cancel()
        brandE1rmJob = viewModelScope.launch(ioDispatcher) {
            // e1RM-mærket hentes on-demand ved åbning af brand-vælgeren; fejl viser arket uden mærker.
            val rawSets = try {
                analyticsRepository.getRawPrSetsForExercises(ids)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to load e1RM badges", e)
                emptyList()
            }
            val computed = rawSets
                .filter { OneRMCalculator.isReliableSet(it.weight, it.reps) }
                .groupBy { it.exerciseId }
                .mapValues { (_, sets) ->
                    sets.maxOf { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) }
                }
            _e1RmByExerciseId.update { current -> current - ids.toSet() + computed }
        }
    }

    fun openBrandPickerForSingle(meta: ExerciseWithMeta) {
        val ex = meta.exercise
        val group = ExerciseListItem.VariantGroup(
            groupKey = "${ex.name.trim().lowercase(Locale.ENGLISH)}_${ex.equipment?.name}",
            name = ex.name,
            equipment = ex.equipment,
            variants = listOf(meta)
        )
        openBrandPicker(group, startAdding = true)
    }

    fun closeBrandPicker() {
        brandE1rmJob?.cancel()
        _brandPickerStartAdding.value = false
        _activeBrandPickerGroup.value = null
    }

    /** Åbner detaljearket med det samme og fylder det fra historikken (UX-022). */
    fun openExerciseDetail(exerciseId: Long) {
        val name = _exercises.value
            .firstOrNull { it.exercise.id == exerciseId }?.exercise?.name.orEmpty()
        _exerciseDetail.value = ExerciseDetailState(exerciseId, name)
        exerciseDetailJob?.cancel()
        exerciseDetailJob = viewModelScope.launch(ioDispatcher) {
            val detail = try {
                val sets = analyticsRepository.getRawPrSetsForExercises(listOf(exerciseId))
                val program = trainingProgramRepository.getActiveProgramFlow().first()
                val slot = program?.let {
                    val days = trainingProgramRepository.getDaysWithSlotsForProgram(it.id).first()
                    nextRotationSlot(days, loggingRepository.getNextScheduledDayId(), exerciseId)
                }
                buildExerciseDetail(exerciseId, name, sets, detailWindowStart(), slot)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to load exercise detail", e)
                ExerciseDetailState(exerciseId, name, isLoading = false)
            }
            _exerciseDetail.update { current ->
                if (current?.exerciseId == exerciseId) detail else current
            }
        }
    }

    fun dismissExerciseDetail() {
        exerciseDetailJob?.cancel()
        _exerciseDetail.value = null
    }

    /** Samme venstrekant som Progress: 12 uger, justeret til ugens mandag. */
    private fun detailWindowStart(): LocalDate = chartPeriodRange(LibraryDetailPeriod, timeSource.today())
        .first
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun updateSelectedIds(transform: (Set<Long>) -> Set<Long>) {
        val updated = transform(_selectedIds.value)
        _selectedIds.value = updated
        savedStateHandle["selected_ids"] = updated.toLongArray()
    }

    fun startSelectionWithItem(id: Long) {
        savedStateHandle["selection_mode"] = true
        _selectionMode.value = true
        updateSelectedIds { it + id }
    }

    fun toggleSelectionMode(enabled: Boolean) {
        savedStateHandle["selection_mode"] = enabled
        _selectionMode.value = enabled
        if (!enabled) {
            updateSelectedIds { emptySet() }
        }
    }

    /** Kaldes før navigation til oprettelse i valgtilstand; bevaret for bagudkompatibilitet. */
    fun prepareCreateWhileSelecting() {
    }

    /** Kaldes når skærmen igen er synlig; bevaret for bagudkompatibilitet. */
    fun cancelPendingCreate() {
    }

    /** Vælger den nyoprettede eller dublet-opdaterede øvelse direkte i valgtilstand (CACHE-06). */
    fun onCreatedExerciseResult(createdId: Long?) {
        if (createdId != null && _selectionMode.value) {
            updateSelectedIds { it + createdId }
        }
    }

    fun onReturnedFromCreate(createdId: Long?) = onCreatedExerciseResult(createdId)

    fun toggleExerciseSelection(id: Long) {
        updateSelectedIds { current ->
            if (id in current) current - id else current + id
        }
    }

    /** Sletter straks (#125.3); Undo-snackbaren gendanner rækken, historikken og programpladserne. */
    fun deleteExercise(exerciseId: Long) {
        val name = _exercises.value
            .firstOrNull { it.exercise.id == exerciseId }?.exercise?.name.orEmpty()
        // A deleted row must not stay selected: the batch bar would count a row that is gone.
        updateSelectedIds { it - exerciseId }
        viewModelScope.launch {
            try {
                exerciseRepository.softDeleteExercise(exerciseId)
                _deletedExercise.value = LibraryDeleteRequest(exerciseId, name)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to delete exercise", e)
                _errorMessage.value = "Failed to delete: ${e.message}"
            }
        }
    }

    /** Editoren sletter selv og sender id og navn tilbage, så biblioteket kan vise Undo (#125.3). */
    fun onExerciseDeletedFromEditor(exerciseId: Long, name: String) {
        updateSelectedIds { it - exerciseId }
        _deletedExercise.value = LibraryDeleteRequest(exerciseId, name)
    }

    /** Fortryder den sidste sletning; rækken, historikken og programpladserne er bevaret. */
    fun undoDelete() {
        val request = _deletedExercise.value ?: return
        _deletedExercise.value = null
        viewModelScope.launch {
            try {
                exerciseRepository.restoreExercise(request.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to restore exercise", e)
                _errorMessage.value = "Failed to undo: ${e.message}"
            }
        }
    }

    fun undoDeleteExercise() = undoDelete()

    fun consumeDeleted() {
        _deletedExercise.value = null
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun onSearchQueryChanged(query: String) {
        savedStateHandle["search_query"] = query
        _searchQuery.value = query
    }

    fun setMuscleFilter(muscle: MuscleGroup?) {
        savedStateHandle["filter_muscle"] = muscle?.name
        _filterMuscle.value = muscle
    }

    fun setEquipmentTypeFilter(equipment: EquipmentType?) {
        savedStateHandle["filter_equipment_type"] = equipment?.name
        _filterEquipmentType.value = equipment
    }

    @OptIn(FlowPreview::class)
    private val baseUiState: Flow<ExerciseLibraryUiState> = combine(
        _exercises,
        _searchQuery.debounce { if (it.isEmpty()) 0L else 300L },
        _filterMuscle,
        _filterEquipmentType,
        _hasInitialLoadCompleted
    ) { exercises, query, muscle, equip, hasLoaded ->
        val filtered = exercises
            .filter { meta ->
                val matchesSearch = query.isBlank() || run {
                    val q = query.trim()
                    val exercise = meta.exercise
                    exercise.name.contains(q, ignoreCase = true) ||
                            brandDisplayName(exercise.brand).contains(q, ignoreCase = true) ||
                            exercise.equipment?.name?.contains(q, ignoreCase = true) == true ||
                            exercise.primaryMuscles.any { it.displayName().contains(q, ignoreCase = true) } ||
                            exercise.secondaryMuscles.any { it.displayName().contains(q, ignoreCase = true) }
                }
                val matchesMuscle = muscle == null || meta.exercise.primaryMuscles.contains(muscle)
                val matchesEquip = equip == null || meta.exercise.equipment == equip
                matchesSearch && matchesMuscle && matchesEquip
            }
            .distinctBy { it.exercise.id }
            // A two-primary exercise is one row in each of its primary groups, unless a filter picks one.
            .flatMap { meta -> meta.libraryGroups(muscle).map { group -> group to meta } }
            .groupBy { it.first }
            .toSortedMap(compareBy { it.ordinal })
            .mapValues { (_, pairs) ->
                pairs.map { it.second }
                    .groupBy { meta -> meta.exercise.name.trim().lowercase(Locale.ENGLISH) to meta.exercise.equipment }
                    .map { (key, variants) ->
                        if (variants.size == 1) {
                            ExerciseListItem.Single(variants.first())
                        } else {
                            ExerciseListItem.VariantGroup(
                                groupKey = "${key.first}_${key.second?.name}",
                                name = variants.first().exercise.name,
                                equipment = key.second,
                                variants = variants.sortedBy { (it.exercise.brand ?: " ").lowercase(Locale.ENGLISH) }
                            )
                        }
                    }
                    .sortedBy { it.sortKey }
            }

        // Tæller rækker som listen viser dem (samme navn + udstyr = én række); en to-primær øvelse står i begge.
        val totalExerciseCountByMuscle = exercises
            .distinctBy { it.exercise.id }
            .flatMap { meta ->
                val rowKey = meta.exercise.name.trim().lowercase(Locale.ENGLISH) to meta.exercise.equipment
                meta.exercise.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }.map { it to rowKey }
            }
            .distinct()
            .groupingBy { it.first }
            .eachCount()

        ExerciseLibraryUiState(
            groupedExercises = filtered,
            searchQuery = query,
            filterMuscle = muscle,
            filterEquipmentType = equip,
            isLoading = !hasLoaded,
            totalExerciseCountByMuscle = totalExerciseCountByMuscle
        )
    }

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        baseUiState,
        _favoriteIds,
        combine(_filterFavoritesOnly, _filterRecentOnly, _brandPickerStartAdding, ::Triple),
        _loadFailed,
        _e1RmByExerciseId
    ) { base, fav, (favOnly, recentOnly, brandStartAdding), loadFailed, e1RmByExerciseId ->
        var grouped = base.groupedExercises
        if (favOnly) {
            grouped = grouped.mapValues { (_, items) ->
                items.filter { item -> item.hasFavorite(fav) }
            }.filterValues { it.isNotEmpty() }
        }
        if (recentOnly) {
            val today = timeSource.today()
            grouped = grouped.mapValues { (_, items) ->
                items.filter { item -> item.isRecent(today) }
            }.filterValues { it.isNotEmpty() }
        }

        val resorted = grouped.mapValues { (_, items) ->
            if (recentOnly) {
                items.sortedWith(
                    compareByDescending<ExerciseListItem> { it.latestPerformedAt() ?: Long.MIN_VALUE }
                        .thenByDescending { it.hasFavorite(fav) }
                        .thenBy { it.sortKey }
                )
            } else {
                items.sortedWith(
                    compareByDescending<ExerciseListItem> { it.hasFavorite(fav) }
                        .thenBy { it.sortKey }
                )
            }
        }
        base.copy(
            groupedExercises = resorted,
            favoriteIds = fav,
            filterFavoritesOnly = favOnly,
            filterRecentOnly = recentOnly,
            loadFailed = loadFailed,
            e1RmByExerciseId = e1RmByExerciseId,
            brandPickerStartAdding = brandStartAdding
        )
    }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ExerciseLibraryUiState(isLoading = true)
        )
}

private fun ExerciseListItem.hasFavorite(favoriteIds: Set<Long>): Boolean = when (this) {
    is ExerciseListItem.Single -> meta.exercise.id in favoriteIds
    is ExerciseListItem.VariantGroup -> variants.any { it.exercise.id in favoriteIds }
}

private fun ExerciseListItem.isRecent(today: LocalDate): Boolean = when (this) {
    is ExerciseListItem.Single -> isRecentExercise(meta.lastPerformedAt, today)
    is ExerciseListItem.VariantGroup -> variants.any { isRecentExercise(it.lastPerformedAt, today) }
}

private fun ExerciseListItem.latestPerformedAt(): Long? = when (this) {
    is ExerciseListItem.Single -> meta.lastPerformedAt
    is ExerciseListItem.VariantGroup -> variants.mapNotNull { it.lastPerformedAt }.maxOrNull()
}

/** Aktivt muskel-filter vinder, ellers alle primære; en to-primær øvelse står i begge grupper. */
private fun ExerciseWithMeta.libraryGroups(activeMuscle: MuscleGroup?): List<MuscleGroup> =
    activeMuscle?.takeIf { exercise.primaryMuscles.contains(it) }?.let { listOf(it) }
        ?: exercise.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }.distinct()
