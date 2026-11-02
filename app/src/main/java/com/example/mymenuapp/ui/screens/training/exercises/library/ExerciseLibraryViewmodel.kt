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
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailState
import com.example.mymenuapp.ui.screens.analytics.buildExerciseDetail
import com.example.mymenuapp.ui.screens.analytics.chartPeriodRange
import com.example.mymenuapp.ui.screens.analytics.nextRotationSlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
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
    val favoriteIds: Set<Long> = emptySet(),
    /** Bedste e1RM over alle pålidelige sæt (all-time) inden for [OneRMCalculator]s reps-loft. */
    val e1RmByExerciseId: Map<Long, Double> = emptyMap(),
    val totalExerciseCountByMuscle: Map<MuscleGroup, Int> = emptyMap(),
    val activeBrandPickerGroup: ExerciseListItem.VariantGroup? = null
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

    private data class LibraryData(
        val exercises: List<ExerciseWithMeta> = emptyList(),
        val e1RmByExerciseId: Map<Long, Double> = emptyMap()
    )

    private val _libraryData = MutableStateFlow(LibraryData())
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

    private var observeExercisesJob: Job? = null

    init {
        viewModelScope.launch {
            userPrefsRepository.getFavoriteExerciseIds().collect { _favoriteIds.value = it }
        }
        viewModelScope.launch {
            _searchQuery.collect { savedStateHandle["search_query"] = it }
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
        viewModelScope.launch {
            _filterMuscle.collect { savedStateHandle["filter_muscle"] = it?.name }
        }
        viewModelScope.launch {
            _filterEquipmentType.collect { savedStateHandle["filter_equipment_type"] = it?.name }
        }
        viewModelScope.launch {
            _filterFavoritesOnly.collect { savedStateHandle["filter_favorites_only"] = it }
        }
        viewModelScope.launch {
            _selectionMode.collect { savedStateHandle["selection_mode"] = it }
        }
        viewModelScope.launch {
            _selectedIds.collect { savedStateHandle["selected_ids"] = it.toLongArray() }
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
                    // e1RM-mærket er tillæg: fejler opslaget, vises biblioteket uden mærker i stedet for at crashe.
                    val rawSets = if (exercises.isEmpty()) emptyList() else try {
                        analyticsRepository.getRawPrSetsForExercises(exercises.map { it.exercise.id })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("ExerciseLibrary", "Failed to load e1RM badges", e)
                        emptyList()
                    }
                    // Bedste e1RM over alle pålidelige sæt (all-time); samme RPE-regel som Progress' key lifts.
                    val e1RmByExerciseId = rawSets
                        .filter { OneRMCalculator.isReliableSet(it.weight, it.reps) }
                        .groupBy { it.exerciseId }
                        .mapValues { (_, sets) ->
                            sets.maxOf { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) }
                        }
                    _libraryData.value = LibraryData(exercises, e1RmByExerciseId)
                    _loadFailed.value = false
                    _hasInitialLoadCompleted.value = true
                }
        }
    }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch { userPrefsRepository.toggleFavoriteExercise(id) }
    }

    fun setFavoritesOnlyFilter(enabled: Boolean) {
        _filterFavoritesOnly.value = enabled
    }

    fun openBrandPicker(group: ExerciseListItem.VariantGroup) {
        _activeBrandPickerGroup.value = group
    }

    fun closeBrandPicker() {
        _activeBrandPickerGroup.value = null
    }

    /** Åbner detaljearket med det samme og fylder det fra historikken (UX-022). */
    fun openExerciseDetail(exerciseId: Long) {
        val name = _libraryData.value.exercises
            .firstOrNull { it.exercise.id == exerciseId }?.exercise?.name.orEmpty()
        _exerciseDetail.value = ExerciseDetailState(exerciseId, name)
        viewModelScope.launch(ioDispatcher) {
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
        _exerciseDetail.value = null
    }

    /** Samme venstrekant som Progress: 12 uger, justeret til ugens mandag. */
    private fun detailWindowStart(): LocalDate = chartPeriodRange(LibraryDetailPeriod, timeSource.today())
        .first
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun startSelectionWithItem(id: Long) {
        _selectionMode.value = true
        _selectedIds.update { it + id }
    }

    fun toggleSelectionMode(enabled: Boolean) {
        _selectionMode.value = enabled
        if (!enabled) {
            _selectedIds.value = emptySet()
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
            _selectedIds.update { it + createdId }
        }
    }

    fun onReturnedFromCreate(createdId: Long?) = onCreatedExerciseResult(createdId)

    fun toggleExerciseSelection(id: Long) {
        _selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    /** Sletter straks (#125.3); Undo-snackbaren gendanner rækken, historikken og programpladserne. */
    fun deleteExercise(exerciseId: Long) {
        val name = _libraryData.value.exercises
            .firstOrNull { it.exercise.id == exerciseId }?.exercise?.name.orEmpty()
        // A deleted row must not stay selected: the batch bar would count a row that is gone.
        _selectedIds.update { it - exerciseId }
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
            loadExercises()
        }
    }

    /** Editoren sletter selv og sender id og navn tilbage, så biblioteket kan vise Undo (#125.3). */
    fun onExerciseDeletedFromEditor(exerciseId: Long, name: String) {
        _selectedIds.update { it - exerciseId }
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
            loadExercises()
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
        _searchQuery.value = query
    }

    fun setMuscleFilter(muscle: MuscleGroup?) {
        _filterMuscle.value = muscle
    }

    fun setEquipmentTypeFilter(equipment: EquipmentType?) {
        _filterEquipmentType.value = equipment
    }

    private val baseUiState: Flow<ExerciseLibraryUiState> = combine(
        _libraryData,
        _searchQuery.debounce(300),
        _filterMuscle,
        _filterEquipmentType,
        _hasInitialLoadCompleted
    ) { library, query, muscle, equip, hasLoaded ->
        val exercises = library.exercises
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
            e1RmByExerciseId = library.e1RmByExerciseId,
            totalExerciseCountByMuscle = totalExerciseCountByMuscle
        )
    }

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        baseUiState,
        _favoriteIds,
        _filterFavoritesOnly,
        _loadFailed
    ) { base, fav, favOnly, loadFailed ->
        var grouped = base.groupedExercises
        if (favOnly) {
            grouped = grouped.mapValues { (_, items) ->
                items.filter { item ->
                    when (item) {
                        is ExerciseListItem.Single -> item.meta.exercise.id in fav
                        is ExerciseListItem.VariantGroup -> item.variants.any { it.exercise.id in fav }
                    }
                }
            }.filterValues { it.isNotEmpty() }
        }

        val resorted = grouped.mapValues { (_, items) ->
            items.sortedWith(
                compareByDescending<ExerciseListItem> { item ->
                    when (item) {
                        is ExerciseListItem.Single -> item.meta.exercise.id in fav
                        is ExerciseListItem.VariantGroup -> item.variants.any { it.exercise.id in fav }
                    }
                }.thenBy { it.sortKey }
            )
        }
        base.copy(
            groupedExercises = resorted,
            favoriteIds = fav,
            filterFavoritesOnly = favOnly,
            loadFailed = loadFailed
        )
    }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ExerciseLibraryUiState(isLoading = true)
        )
}

/** Aktivt muskel-filter vinder, ellers alle primære; en to-primær øvelse står i begge grupper. */
private fun ExerciseWithMeta.libraryGroups(activeMuscle: MuscleGroup?): List<MuscleGroup> =
    activeMuscle?.takeIf { exercise.primaryMuscles.contains(it) }?.let { listOf(it) }
        ?: exercise.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }.distinct()
