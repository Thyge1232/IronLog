package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named

/** Builds one day's page; behind an interface so a test can hand over a ready-built page. */
interface WorkoutPageLoader {

    /** Shared with the ViewModel, so loader and reader can never hold different caches. */
    val caches: PageSupportCaches

    /** Everything needed to draw [date], or an empty page on a rest day. Never throws for "no workout". */
    suspend fun load(date: LocalDate, periodization: ProgramPeriodization?): WorkoutPageState
}

/** What the IO phase gathers; [periodization] is a parameter so one page is built against one week. */
private data class PageLoadDbResult(
    val workout: PlannedWorkout,
    val exercisesWithSets: List<PlannedExerciseWithSets>,
    val tplSnapshot: Map<Long, Exercise?>,
    val histSnapshot: Map<Long, List<SetInput>>,
    val prSnapshot: Map<Long, Double>,
    val blockPrSnapshot: Map<Long, Double>
)

class DefaultWorkoutPageLoader @Inject constructor(
    private val loggingRepository: LoggingRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource = com.example.mymenuapp.di.TimeSourceModule.provideTimeSource(),
) : WorkoutPageLoader {

    override val caches: PageSupportCaches = PageSupportCaches()
    private val inFlightTemplates = ConcurrentHashMap<Long, CompletableDeferred<Exercise?>>()

    private suspend fun fetchTemplatesCoalesced(missingIds: List<Long>): Map<Long, Exercise?> {
        if (missingIds.isEmpty()) return emptyMap()
        val owned = LinkedHashMap<Long, CompletableDeferred<Exercise?>>()
        val awaiting = LinkedHashMap<Long, CompletableDeferred<Exercise?>>()
        missingIds.distinct().forEach { id ->
            val fresh = CompletableDeferred<Exercise?>()
            val existing = inFlightTemplates.putIfAbsent(id, fresh)
            if (existing == null) owned[id] = fresh else awaiting[id] = existing
        }
        val result = LinkedHashMap<Long, Exercise?>()
        if (owned.isNotEmpty()) {
            try {
                val fetched = exerciseRepository.getExercisesByIds(owned.keys).associateBy { it.id }
                owned.forEach { (id, deferred) ->
                    val exercise = fetched[id]
                    deferred.complete(exercise)
                    if (exercise != null) result[id] = exercise
                }
            } catch (t: Throwable) {
                owned.values.forEach { it.completeExceptionally(t) }
                throw t
            } finally {
                owned.forEach { (id, deferred) -> inFlightTemplates.remove(id, deferred) }
            }
        }
        awaiting.forEach { (id, deferred) ->
            val exercise = deferred.await()
            if (exercise != null) result[id] = exercise
        }
        return result
    }

    override suspend fun load(
        date: LocalDate,
        periodization: ProgramPeriodization?
    ): WorkoutPageState {
        val dbResult = fetch(date, periodization) ?: return WorkoutPageState.empty(date)
        return withContext(defaultDispatcher) { build(date, dbResult, periodization) }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PHASE 1: DB + IO
    // ═══════════════════════════════════════════════════════════════════════

    private suspend fun fetch(
        date: LocalDate,
        periodization: ProgramPeriodization?
    ): PageLoadDbResult? = withContext(ioDispatcher) {
        val workout = loggingRepository.getWorkoutByDate(date) ?: return@withContext null

        val exercisesWithSets = loggingRepository.getExercisesWithSetsSync(workout.id)
        val templateIds = exercisesWithSets.map { it.exercise.exerciseId }.distinct()
        val missingTplIds = caches.missingTemplateIds(templateIds)
        val missingPrIds = caches.missingPrIds(workout.id, templateIds)
        val blockType = periodization?.blockType?.name

        val fetched = coroutineScope {
            val tpl = async {
                if (missingTplIds.isNotEmpty()) {
                    fetchTemplatesCoalesced(missingTplIds)
                } else emptyMap<Long, Exercise?>()
            }
            val hist = async {
                if (templateIds.isNotEmpty()) {
                    loggingRepository.getExercisesHistory(templateIds, date)
                } else emptyMap<Long, List<SetInput>>()
            }
            // Both historical bests leave THIS workout out. Sets are persisted as they
            // are logged, so including it makes "did I beat my best" unsatisfiable.
            val prs = async {
                if (missingPrIds.isNotEmpty()) {
                    loggingRepository.getPersonalRecordsForExercises(
                        missingPrIds, excludeWorkoutId = workout.id
                    )
                } else emptyMap<Long, Double>()
            }
            val blockPrs = async {
                if (blockType != null && templateIds.isNotEmpty()) {
                    workoutRepository.getBlockPRsForExercises(
                        templateIds, blockType, excludeWorkoutId = workout.id
                    )
                } else emptyMap<Long, Double>()
            }
            FetchedPageData(tpl.await(), hist.await(), prs.await(), blockPrs.await())
        }

        caches.putTemplates(fetched.templates)
        val cachedPrs = if (missingPrIds.isNotEmpty()) {
            missingPrIds.associateWith { id -> fetched.personalRecords[id] ?: 0.0 }
        } else {
            fetched.personalRecords
        }
        caches.putPersonalRecords(workout.id, cachedPrs)

        PageLoadDbResult(
            workout = workout,
            exercisesWithSets = exercisesWithSets,
            // Merged with what was just fetched rather than re-read from the cache: a prune
            // running between the write and the read would otherwise take a template out from
            // under a page that is mid-build, and the row would render as "Unknown Exercise".
            tplSnapshot = caches.templateSnapshot() + fetched.templates,
            histSnapshot = fetched.history,
            prSnapshot = caches.personalRecordsForWorkout(workout.id) + cachedPrs,
            blockPrSnapshot = fetched.blockPersonalRecords
        )
    }

    private data class FetchedPageData(
        val templates: Map<Long, Exercise?>,
        val history: Map<Long, List<SetInput>>,
        val personalRecords: Map<Long, Double>,
        val blockPersonalRecords: Map<Long, Double>
    )

    // ═══════════════════════════════════════════════════════════════════════
    // PHASE 2: CPU
    // ═══════════════════════════════════════════════════════════════════════

    private fun build(
        date: LocalDate,
        db: PageLoadDbResult,
        periodization: ProgramPeriodization?
    ): WorkoutPageState {
        val workout = db.workout
        val setsMap = db.exercisesWithSets.associate { rel ->
            rel.exercise.id to rel.sets.sortedBy { it.setNumber }
        }

        val displayList = db.exercisesWithSets.map { rel ->
            val ex = rel.exercise
            val sets = setsMap[ex.id] ?: emptyList()
            val history = db.histSnapshot[ex.exerciseId] ?: emptyList()
            val historicalBest = db.prSnapshot[ex.exerciseId] ?: 0.0
            // Shared with the session screens: same reliability and warm-up rule in all four PR sites.
            val currentBest = sessionBestE1Rm(sets)

            val parsedStrategy = parseStrategy(ex.progressionStrategyJson)

            val parsedPreset = ProgressionPreset.fromStored(ex.progressionPreset)

            val activeStrategy = (parsedStrategy as? ProgressionStrategy.RpeAuto)?.let {
                adjustStrategyForBlock(it, periodization, parsedPreset)
            } ?: parsedStrategy

            val targetDisplay = if (workout.isCompleted) {
                completedSummary(sets)
            } else {
                buildTargetDisplay(
                    nextWeight = ex.nextSessionTargetWeight,
                    nextReps = ex.nextSessionTargetReps,
                    nextRpe = ex.nextSessionTargetRpe,
                    prescribedWeight = ex.targetWeight,
                    // A free session has no prescription; the stored default is not a plan.
                    strategy = activeStrategy.takeIf { workout.dayId != 0L },
                    periodization = periodization
                )
            }

            ExerciseWithSets(
                clientId = caches.clientIdFor(ex.id),
                exercise = ex,
                blockBest1RM = db.blockPrSnapshot[ex.exerciseId] ?: 0.0,
                template = db.tplSnapshot[ex.exerciseId] ?: Exercise(
                    id = ex.exerciseId,
                    name = "Unknown Exercise",
                    primaryMuscles = persistentListOf(),
                    brand = null,
                    equipment = null
                ),
                sets = sets.toImmutableList(),
                history = history.toImmutableList(),
                previousSetsByNumber = history.associate { prev ->
                    prev.setNumber to PreviousSetUi(prev.weight, prev.reps, prev.rpe)
                }.toImmutableMap(),
                suggestedWeight = calculateLoadSuggestion(
                    ex, history, historicalBest, parsedStrategy
                ),
                isPrInSession = PrCalculator.isNewPr(currentBest, historicalBest),
                historicalBest1RM = historicalBest,
                progressionStrategy = activeStrategy,
                progressionPreset = parsedPreset,
                targetDisplay = targetDisplay
            )
        }

        val withBackoffs =
            if (workout.isCompleted) displayList else displayList.map(::withPreviewBackoffs)

        return WorkoutPageState(
            date = date,
            isLoading = false,
            workout = workout,
            exercises = withBackoffs.toImmutableList(),
            totalVolume = withBackoffs.sumOf { ex ->
                ex.sets.filter { it.isCompleted }.sumOf { it.volume }
            },
            hasWorkout = true,
            loadedAt = timeSource.wallClockMs()
        )
    }

    /** Parsed once per JSON string; the shared parser owns the legacy fallback. */
    private fun parseStrategy(strategyJson: String?): ProgressionStrategy? {
        val json = strategyJson?.takeIf { it.isNotBlank() } ?: return null
        caches.parsedStrategy(json)?.let { return it }
        return ProgressionStrategyParser.parseOrNull(json)
            ?.also { caches.putParsedStrategy(json, it) }
    }

    /** Adds the greyed-out back-off rows the strategy wants, without ever removing a logged one. */
    private fun withPreviewBackoffs(exWithSets: ExerciseWithSets): ExerciseWithSets {
        val strategy = exWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto
            ?: return exWithSets
        val set1 = exWithSets.sets.firstOrNull { it.setNumber == 1 } ?: return exWithSets
        val metrics = ProgressionEngine.calculatePreviewBackoffs(
            set1.weight, set1.rpe ?: strategy.targetRpe, strategy
        )
        if (metrics.isEmpty()) return exWithSets

        val desiredTotal = 1 + metrics.size
        val existingCount = exWithSets.sets.size
        if (existingCount >= desiredTotal) return exWithSets

        val newBackoffs = buildPreviewSetInputs(
            metrics.take(desiredTotal - existingCount),
            exWithSets.exercise.id,
            exWithSets.sets.maxOf { it.setNumber } + 1
        )
        return exWithSets.copy(sets = (exWithSets.sets + newBackoffs).toImmutableList())
    }
}
