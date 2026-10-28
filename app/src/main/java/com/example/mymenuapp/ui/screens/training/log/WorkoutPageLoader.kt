package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.OneRMCalculator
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
            // Same validity rule as the stored record, or a 15-rep e1RM would claim a PR (#78).
            val currentBest = sets
                .filter { it.isCompleted && OneRMCalculator.isReliableSet(it.weight, it.reps) }
                .maxOfOrNull { it.estimated1RM } ?: 0.0

            val parsedStrategy = parseStrategy(ex.progressionStrategyJson)
                ?: fallbackStrategy(ex)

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
                    nextWeight = ex.nextSessionTargetWeight,
                    nextReps = ex.nextSessionTargetReps,
                    nextRpe = ex.nextSessionTargetRpe,
                    prescribedWeight = ex.targetWeight,
                    strategy = activeStrategy,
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
                suggestedWeight = calculateLoadSuggestion(
                    ex, history, historicalBest, parsedStrategy
                ),
                isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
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
            loadedAt = System.currentTimeMillis()
        )
    }

    /** Parsed once per JSON string. The second decode is not redundant: pre-sealed rows hold a
     *  bare `RpeAuto` that the polymorphic decoder rejects. */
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

    /** Rebuilt from loose columns for pre-JSON rows; only when a back-off percentage is set. */
    private fun fallbackStrategy(
        ex: com.example.mymenuapp.data.models.PlannedExercise
    ): ProgressionStrategy? {
        return caches.fallbackStrategy(ex.exerciseId)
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
