package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.program.create.resolveProgressionPreset
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named

/**
 * Builds one day's page: everything between "the lifter swiped to this date" and a finished
 * [WorkoutPageState].
 *
 * ## Why this is a separate type
 *
 * `WorkoutSessionViewModel` admits in CLAUDE.md that set logging, page loading and finishing a
 * workout are untested. The reason was never the page cache — that is a field in `_state`, and a
 * field can always be set. It was that the only route to a *populated* cache ran through this
 * code, which needs six repository calls stubbed in the right order before a single
 * [WorkoutPageState] exists. Behind an interface with one method, a test hands over a
 * ready-built page and the rest of the ViewModel becomes reachable.
 *
 * What deliberately did **not** move: the load generation counter, the per-date job map, cache
 * eviction and `addPageToCacheLimited`. Those are about which loads win and what is kept in
 * memory — genuine ViewModel concerns, and moving them would have produced a loader that owns
 * the screen's state instead of one that answers a question.
 */
interface WorkoutPageLoader {

    /**
     * The caches this loader fills, shared with the ViewModel that reads them.
     *
     * Exposed here rather than injected separately so the two can never be handed different
     * instances — a loader warming a cache nobody reads is a bug with no symptom.
     */
    val caches: PageSupportCaches

    /**
     * Everything needed to draw [date], or [WorkoutPageState.empty] if nothing is scheduled.
     *
     * [periodization] is taken as a parameter, not read from the ViewModel's state, because the
     * whole page has to be built against one week. The version this replaced read
     * `_state.value.activeProgramPeriodization` twice — once to choose the block for the PR
     * query, then again per exercise — so a program advancing mid-load could produce a page whose
     * targets and whose records disagreed about which block it was.
     *
     * Never throws for "no workout"; that is a normal answer, and an empty page is what the
     * screen shows for a rest day.
     */
    suspend fun load(date: LocalDate, periodization: ProgramPeriodization?): WorkoutPageState
}

/**
 * What the IO phase gathers before any of it is turned into display rows.
 *
 * The two phases are split on purpose: everything here is a database or disk read and belongs on
 * the IO dispatcher, while the work that consumes it is JSON parsing and arithmetic over every
 * set on the page and belongs on Default. Doing the second half on IO put visible parsing work on
 * a thread pool sized for blocking calls.
 */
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
    @Named("ironlog_json") private val jsonParser: Json,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
) : WorkoutPageLoader {

    override val caches: PageSupportCaches = PageSupportCaches()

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
                    exerciseRepository.getExercisesByIds(missingTplIds.toSet()).associateBy { it.id }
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
        caches.putPersonalRecords(workout.id, fetched.personalRecords)

        PageLoadDbResult(
            workout = workout,
            exercisesWithSets = exercisesWithSets,
            // Merged with what was just fetched rather than re-read from the cache: a prune
            // running between the write and the read would otherwise take a template out from
            // under a page that is mid-build, and the row would render as "Unknown Exercise".
            tplSnapshot = caches.templateSnapshot() + fetched.templates,
            histSnapshot = fetched.history,
            prSnapshot = caches.personalRecordsForWorkout(workout.id) + fetched.personalRecords,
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
            val currentBest = sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0

            val parsedStrategy = parseStrategy(ex.progressionStrategyJson)
                ?: fallbackStrategy(ex, db.tplSnapshot)

            val parsedPreset = resolveProgressionPreset(
                jsonParser = jsonParser,
                storedPreset = ex.progressionPreset,
                strategyJson = ex.progressionStrategyJson,
                blockType = periodization?.blockType ?: BlockType.ACCUMULATION,
                weekInBlock = periodization?.weekInBlock ?: 1
            )

            val activeStrategy = (parsedStrategy as? ProgressionStrategy.RpeAuto)?.let {
                adjustStrategyForBlock(it, periodization, parsedPreset)
            } ?: parsedStrategy

            val targetDisplay = if (workout.isCompleted) {
                completedSummary(sets)
            } else {
                buildTargetDisplay(
                    ex.nextSessionTargetWeight,
                    ex.nextSessionTargetReps,
                    ex.nextSessionTargetRpe,
                    activeStrategy,
                    periodization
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
                suggestedWeight = calculateLoadSuggestion(
                    ex, history, historicalBest, parsedStrategy
                ),
                isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                historicalBest1RM = historicalBest,
                fatigueStatus = AnalyticsCalculator.checkFatigue(currentBest, historicalBest),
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
            loadedAt = System.currentTimeMillis()
        )
    }

    /**
     * The stored strategy, parsed once per distinct JSON string.
     *
     * The second `decodeFromString` is not redundant. Rows written before `ProgressionStrategy`
     * became a sealed hierarchy hold a bare `RpeAuto` object with no discriminator, which the
     * polymorphic decoder rejects; those are still the majority of a long-lived program's rows.
     */
    private fun parseStrategy(strategyJson: String?): ProgressionStrategy? {
        val json = strategyJson?.takeIf { it.isNotBlank() } ?: return null
        caches.parsedStrategy(json)?.let { return it }
        val parsed = runCatching {
            jsonParser.decodeFromString<ProgressionStrategy>(json)
        }.getOrElse {
            runCatching {
                jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(json) as ProgressionStrategy
            }.getOrNull()
        }
        return parsed?.also { caches.putParsedStrategy(json, it) }
    }

    /**
     * A strategy reconstructed from the loose columns, for an exercise that has back-off
     * percentages but no strategy JSON — the shape every row had before the JSON column existed.
     *
     * Only when a back-off percentage is actually set: inventing an RPE strategy for a plain
     * straight-sets exercise would put a back-off plan under a lift the lifter never asked to
     * back off on.
     */
    private fun fallbackStrategy(
        ex: com.example.mymenuapp.data.models.PlannedExercise,
        tplSnapshot: Map<Long, Exercise?>
    ): ProgressionStrategy? {
        caches.fallbackStrategy(ex.exerciseId)?.let { return it }
        val backoff = ex.backoffPercentage
        if (backoff == null || backoff <= 0f) return null
        val fallback = ProgressionStrategy.RpeAuto(
            targetReps = ex.targetReps,
            targetRpe = ex.targetRpe ?: 8f,
            backoffPercentage = backoff,
            backoffSetCount = ex.backoffSetCount ?: 2,
            smallestIncrementKg = tplSnapshot[ex.exerciseId]?.preferredIncrementKg?.toFloat() ?: 2.5f
        )
        caches.putFallbackStrategy(ex.exerciseId, fallback)
        return fallback
    }

    /**
     * What a finished exercise reads as, in place of a target it is no longer working towards.
     *
     * Auto-generated sets are left out of the top-set search: a back-off is by construction
     * lighter than the set it follows, so including them cannot change the maximum, but they can
     * change the *count* — and "✓ 4 × 100×5" for one top set plus three back-offs would claim
     * work that was never done at that weight.
     */
    private fun completedSummary(sets: List<SetInput>): String? {
        val completedManual = sets.filter { it.isCompleted && !it.isAutoGenerated }
        val topSet = completedManual.maxByOrNull { it.estimated1RM } ?: return null
        val rpeStr = topSet.rpe?.let { " @${formatRpe(it)}" } ?: ""
        val topStr = "${formatWeight(topSet.weight)}×${topSet.reps}$rpeStr"
        return when {
            completedManual.size <= 1 -> "✓ $topStr"
            completedManual.distinctBy { it.weight to it.reps }.size == 1 ->
                "✓ ${completedManual.size} × $topStr"
            else -> "✓ Top $topStr"
        }
    }

    /**
     * Adds the greyed-out back-off rows an RPE exercise is going to want, without ever removing
     * one.
     *
     * `existingCount >= desiredTotal` returns untouched rather than truncating: rows already
     * there may have been logged, and a preview must not delete a set the lifter completed.
     */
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
