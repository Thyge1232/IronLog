package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.displayName
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.RotationSession
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExerciseWithSetsManual
import com.example.mymenuapp.domain.ai.WeeklyVolumeData
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.adjustStrategyForBlock
import com.example.mymenuapp.ui.screens.training.log.buildTargetDisplay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

internal data class AiExportLoadResult(
    val workouts: List<WorkoutWithExercisesAndSetsManual>,
    val availableExercises: List<ExerciseOption>,
    val weeklyVolume: Map<Int, WeeklyVolumeData>,
    val programContext: AiReportEngine.ActiveProgramContext?,
    val effectiveTargets: Map<MuscleGroup, Int>,
    val baselineTargets: Map<MuscleGroup, Int>,
    val orphanNames: Map<Long, String>,
    val savedIds: Set<Long>,
    val droppedTrendCount: Int,
    val extendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>?,
    val splitCache: Pair<Long, String>?,
)

internal class AiExportDataLoader(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
) {

    private val jsonParser = Json { ignoreUnknownKeys = true }

    suspend fun load(
        range: Pair<LocalDate, LocalDate>,
        currentDateProvider: () -> LocalDate,
        presetExerciseIds: () -> Set<Long>?,
        cachedSplitDescription: String?,
        cachedSplitProgramId: Long?,
    ): AiExportLoadResult = coroutineScope {
        // One report window: the summary, set log and strength trend all read this pair.
        val (windowStart, windowEnd) = range
        val aggregates = analyticsRepository.getCompletedWorkoutsAggregated(windowStart, windowEnd)
        val allBaseIds = aggregates.flatMap { it.exercises }.map { it.exercise.exerciseId }.toSet()

        val now = currentDateProvider()
        val frequencyEnd = windowEnd
        // The frequency rows are padded from Monday and each is counted as seven days, so the
        // sessions must be fetched from that Monday too: a Wednesday start left the first row
        // holding five days of work while the report called the missing two rest days.
        val frequencyStart = minOf(windowStart, now.minusWeeks(8))
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        val exerciseLookupDeferred = async { exerciseRepository.getExercisesByIds(allBaseIds).associateBy { it.id } }
        val savedIdsDeferred = async { userPrefsRepository.getAiSelectedExercises().first() }
        val frequencyDeferred = async(ioDispatcher) { analyticsRepository.getCompletedWorkoutDatesInRange(frequencyStart, frequencyEnd) }
        val activeProgramDeferred = async(ioDispatcher) { trainingProgramRepository.getActiveProgramFlow().first() }
        val baselineTargetsDeferred = async(ioDispatcher) { targetRepository.getAllTargetsFlow().first() }

        val exerciseLookup = exerciseLookupDeferred.await()
        val sessionCountMap = mutableMapOf<Long, Int>()
        aggregates.forEach { w ->
            w.exercises.map { it.exercise.exerciseId }.distinct().forEach { id ->
                sessionCountMap[id] = (sessionCountMap[id] ?: 0) + 1
            }
        }

        val availableOptions = aggregates
            .flatMap { it.exercises }
            .map { it.exercise.exerciseId }
            .distinct()
            .mapNotNull { exId ->
                val ex = exerciseLookup[exId] ?: return@mapNotNull null
                ExerciseOption(
                    id = exId,
                    name = ex.name,
                    sessionCount = sessionCountMap[exId] ?: 0,
                    equipment = ex.equipment?.name,
                    brand = ex.brand
                )
            }
            .groupBy { Triple(it.name, it.equipment, it.brand) }
            .map { (_, group) ->
                ExerciseOption(
                    id = group.maxByOrNull { it.sessionCount }?.id ?: group.first().id,
                    name = group.first().name,
                    sessionCount = group.sumOf { it.sessionCount },
                    equipment = group.first().equipment,
                    brand = group.first().brand
                )
            }
            .sortedBy { it.name }

        val workoutsForUi = aggregates.map { aggregate ->
            WorkoutWithExercisesAndSetsManual(
                workout = aggregate.workout,
                exercises = aggregate.exercises.map { exAgg ->
                    ExerciseWithSetsManual(
                        exercise = exAgg.exercise,
                        exerciseName = exerciseLookup[exAgg.exercise.exerciseId]
                            ?.displayName() ?: "Exercise",
                        sets = exAgg.sets
                    )
                }
            )
        }

        // Rotation slicing matches the app's balance measure; ISO weeks is the fallback
        // when no active program or no inferable rotation boundary exists.
        val rotationSlicer = buildRotationSlicer(activeProgramDeferred.await(), now, windowStart)

        val weeklyVolume = withContext(defaultDispatcher) {
            workoutsForUi.groupBy { workout ->
                val d = workout.workout.scheduledDate
                rotationSlicer?.keyFor(d) ?: run {
                    val weekYear = d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
                    val week = d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                    weekYear * 100 + week
                }
            }.mapValues { (_, weekWorkouts) ->
                val primary = mutableMapOf<MuscleGroup, Double>()
                val secondary = mutableMapOf<MuscleGroup, Double>()
                val rpeList = mutableListOf<Float>()

                weekWorkouts.forEach { w ->
                    w.exercises.forEach { ex ->
                        val hardSets = ex.sets.filter { HardSetConstants.isHardSet(it) }
                        hardSets.forEach { set ->
                            set.rpe?.let { rpeList.add(it) }
                            val details = exerciseLookup[ex.exercise.exerciseId]
                            // Kept in separate buckets — see WeeklyVolumeData. Summing
                            // them and comparing the total to a primary-only target is
                            // what made the prompt and the heatmap disagree.
                            details?.primaryMuscles?.ifEmpty { listOf(MuscleGroup.CORE) }?.forEach { m ->
                                primary[m] = (primary[m] ?: 0.0) + 1.0
                            }
                            details?.secondaryMuscles?.forEach { m ->
                                secondary[m] = (secondary[m] ?: 0.0) + 0.5
                            }
                        }
                    }
                }
                val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
                val anyDate = weekWorkouts.first().workout.scheduledDate
                WeeklyVolumeData(
                    muscleVolumes = primary,
                    secondaryVolumes = secondary,
                    avgRpe = avgRpe,
                    label = rotationSlicer?.labelFor(anyDate),
                    windowDays = rotationSlicer?.lengthDays ?: 7
                )
            }
        }

        val savedIds = presetExerciseIds() ?: savedIdsDeferred.await()
        val validSavedIds = savedIds.intersect(availableOptions.map { it.id }.toSet())
        val availableIdSet = availableOptions.map { it.id }.toSet()
        val orphanIds = savedIds - availableIdSet
        val orphanNames = if (orphanIds.isNotEmpty()) {
            withContext(ioDispatcher) {
                exerciseRepository.getExercisesByIds(orphanIds).associate { it.id to it.name }
            }
        } else emptyMap()
        // Same start and end as the totals above, so the trend section cannot describe a
        // different period than the rest of the report.
        val extendedTrendData = if (validSavedIds.isNotEmpty()) {
            analyticsRepository.getExtended1RMTrendData(validSavedIds, windowStart, windowEnd)
        } else null

        val extendedFrequencyDays = frequencyDeferred.await()

        // Pad missing weeks so an absent week counts as zero instead of shifting the average.
        val groupedDays = extendedFrequencyDays.groupBy { d ->
            val weekYear = d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
            val week = d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            weekYear * 100 + week
        }
        val paddedFrequencyWeeks = mutableMapOf<Int, List<LocalDate>>()
        // frequencyStart is already the Monday the first row starts on.
        var currentDate = frequencyStart
        while (!currentDate.isAfter(frequencyEnd)) {
            val weekYear = currentDate.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
            val week = currentDate.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            val key = weekYear * 100 + week
            paddedFrequencyWeeks[key] = groupedDays[key] ?: emptyList()
            currentDate = currentDate.plusWeeks(1)
        }

        val activeProgram = activeProgramDeferred.await()
        var splitCache: Pair<Long, String>? = null
        val programContext = activeProgram?.let { program ->
            val splitDesc = cachedSplitDescription?.takeIf { cachedSplitProgramId == program.id }
                ?: run {
                    val days = withContext(ioDispatcher) {
                        trainingProgramRepository.getWorkoutDaysForProgram(program.id).first()
                    }
                    buildSplitDescription(days)
                }
            splitCache = program.id to splitDesc
            val nextSession = buildNextSession(program, exerciseLookup)

            AiReportEngine.ActiveProgramContext(
                name = program.name,
                blockType = BlockType.fromString(program.blockType),
                week = program.weekInBlock.coerceAtLeast(1),
                splitDescription = splitDesc,
                programId = program.id,
                extendedFrequencyWeeks = paddedFrequencyWeeks,
                nextSession = nextSession,
            )
        }

        val baselineTargets = baselineTargetsDeferred.await()
        val volumeMultiplier = programContext?.blockType?.weekConfig(programContext.week)?.volumeMultiplier
        val effectiveTargets = MuscleGroup.entries.associateWith { muscle ->
            computeEffectiveTarget(muscle, baselineTargets[muscle], volumeMultiplier)
        }

        AiExportLoadResult(
            workouts = workoutsForUi,
            availableExercises = availableOptions,
            weeklyVolume = weeklyVolume,
            programContext = programContext,
            effectiveTargets = effectiveTargets,
            baselineTargets = baselineTargets,
            orphanNames = orphanNames,
            savedIds = savedIds,
            droppedTrendCount = savedIds.size - validSavedIds.size,
            extendedTrendData = extendedTrendData,
            splitCache = splitCache,
        )
    }

    // `nextSessionTarget*` outranks the slot in the Today card, so the export asks the same
    // function rather than re-deriving a weight of its own.
    private suspend fun buildNextSession(
        program: ProgramTemplate?,
        exerciseLookup: Map<Long, Exercise>,
    ): AiReportEngine.NextSession? {
        val programId = program?.id ?: return null
        val days = withContext(ioDispatcher) {
            trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()
        }.filter { !it.day.isRestDay }
        if (days.isEmpty()) return null

        val nextDayId = withContext(ioDispatcher) { loggingRepository.getNextScheduledDayId() }
        val day = days.firstOrNull { it.day.id == nextDayId } ?: days.first()

        val blockType = BlockType.fromString(program.blockType)
        val week = program.weekInBlock.coerceAtLeast(1)
        val periodization = ProgramPeriodization(
            programId = program.id,
            programName = program.name,
            blockType = blockType,
            weekInBlock = week,
            currentWeek = week,
            progressionScheme = ""
        )

        // The newest completed plan for this day, i.e. the row Today starts from. A lookup by day
        // id, not a date window: a six-month break must not erase the target the app will serve.
        val lastPlannedByExercise = withContext(ioDispatcher) {
            loggingRepository.getLastCompletedExercisesForDay(day.day.id)
        }.associateBy { it.exerciseId }

        // The lookup only holds exercises that were logged in the window. A slot the lifter has
        // not trained recently would otherwise print as "Exercise 41".
        val missing = day.slots.map { it.exerciseId }.toSet() - exerciseLookup.keys
        val names = if (missing.isEmpty()) exerciseLookup else exerciseLookup +
                withContext(ioDispatcher) {
                    exerciseRepository.getExercisesByIds(missing).associateBy { it.id }
                }

        return AiReportEngine.NextSession(
            dayName = day.day.name,
            slots = day.slots.sortedBy { it.orderIndex }.map { slot ->
                AiReportEngine.NextSessionSlot(
                    exerciseName = names[slot.exerciseId]?.displayName()
                        ?: "Exercise ${slot.exerciseId}",
                    targetDisplay = resolveNextSessionTarget(
                        slot = slot,
                        planned = lastPlannedByExercise[slot.exerciseId],
                        periodization = periodization,
                        jsonParser = jsonParser
                    ),
                    sets = slot.targetSets,
                    progressionStrategyJson = slot.progressionStrategyJson,
                    progressionPreset = slot.progressionPreset
                )
            }
        )
    }

    /** Maps a session date onto the rotation it belongs to. */
    private class RotationSlicer(
        val lengthDays: Int,
        private val sessions: List<RotationSession>,
        private val trainingDays: Int,
        private val restDaysPerRotation: Int,
        private val restDaysInList: Int,
        private val today: LocalDate,
    ) {
        private val cache = mutableMapOf<LocalDate, RotationRange>()

        // Fixed grid for dates no anchored boundary reaches (before the active program, or in a
        // training break): whole steps of lengthDays from the earliest known session. Without it
        // windowContaining returns a rolling window keyed by the date itself, one row per date.
        private val gridOrigin: LocalDate = sessions.minOf { it.date }

        private fun rangeFor(date: LocalDate): RotationRange = cache.getOrPut(date) {
            val found = window(date)
            if (found.anchored) return@getOrPut found
            val steps = Math.floorDiv(ChronoUnit.DAYS.between(gridOrigin, date), lengthDays.toLong())
            val bucketStart = gridOrigin.plusDays(steps * lengthDays)
            val bucketEnd = bucketStart.plusDays((lengthDays - 1).toLong())
            // Keep the grid row disjoint from anchored rotations, so no two labels overlap: start
            // after the anchored rotation reaching into the bucket, stop before the first one in it.
            val previous = window(bucketStart.minusDays(1))
            val start = if (previous.anchored) maxOf(bucketStart, previous.end.plusDays(1)) else bucketStart
            var firstAnchored: LocalDate? = null
            var d = start
            while (firstAnchored == null && !d.isAfter(bucketEnd)) {
                if (window(d).anchored) firstAnchored = d
                d = d.plusDays(1)
            }
            val end = firstAnchored?.minusDays(1) ?: bucketEnd
            RotationRange(
                start = start,
                end = minOf(end, today),
                lengthDays = lengthDays,
                anchored = false,
                isCurrent = !end.isBefore(today)
            )
        }

        private fun window(date: LocalDate): RotationRange = RotationCalculator.windowContaining(
            sessions = sessions,
            trainingDays = trainingDays,
            restDaysPerRotation = restDaysPerRotation,
            restDaysInList = restDaysInList,
            date = date,
            today = today
        )

        /** Ordered key: the rotation's first day, so sorting the map sorts chronologically. */
        fun keyFor(date: LocalDate): Int = rangeFor(date).start.toEpochDay().toInt()

        fun labelFor(date: LocalDate): String {
            val r = rangeFor(date)
            val partial = if (r.isCurrent) " · in progress" else ""
            return "Rotation ${r.start.format(dateLabel)}–${r.end.format(dateLabel)}$partial"
        }

        private companion object {
            val dateLabel: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
        }
    }

    // Null when the export must stay on calendar weeks: no active program, or a rotation
    // boundary that could not be inferred from the logged sessions.
    private suspend fun buildRotationSlicer(
        program: ProgramTemplate?,
        today: LocalDate,
        windowStart: LocalDate,
    ): RotationSlicer? {
        val programId = program?.id ?: return null
        val days = withContext(ioDispatcher) {
            trainingProgramRepository.getWorkoutDaysForProgram(programId).first()
        }
        val trainingDays = days.count { !it.isRestDay }
        if (trainingDays <= 0) return null

        val sessions = withContext(ioDispatcher) {
            // The boundaries must reach back past the export window. With a fixed horizon a
            // 6-month export had no boundary for its oldest sessions, and each of those dates
            // became its own rolling "rotation" (57 rows against 23 real ones).
            val since = minOf(today.minusDays(LOOKBACK_DAYS), windowStart.minusDays(LOOKBACK_DAYS))
            analyticsRepository.getCompletedSessionDays(programId, since).first()
        }
        if (sessions.isEmpty()) return null

        val restDaysInList = days.count { it.isRestDay }
        val probe = RotationCalculator.windowContaining(
            sessions = sessions,
            trainingDays = trainingDays,
            restDaysPerRotation = program.restDaysPerRotation,
            restDaysInList = restDaysInList,
            date = today,
            today = today
        )
        if (!probe.anchored) return null

        return RotationSlicer(
            lengthDays = probe.lengthDays,
            sessions = sessions,
            trainingDays = trainingDays,
            restDaysPerRotation = program.restDaysPerRotation,
            restDaysInList = restDaysInList,
            today = today
        )
    }

    private companion object {
        /** The rotation anchor must be found within this horizon. */
        const val LOOKBACK_DAYS = 120L
    }
}

/** One next-session row resolved like Today's card: a complete computed target wins, else the slot. */
internal fun resolveNextSessionTarget(
    slot: ExerciseSlot,
    planned: PlannedExercise?,
    periodization: ProgramPeriodization,
    jsonParser: Json,
): String? {
    val preset = ProgressionPreset.fromStored(slot.progressionPreset)
    val strategy = parseRpeAuto(slot.progressionStrategyJson, jsonParser)
        ?.let { adjustStrategyForBlock(it, periodization, preset) }
    return buildTargetDisplay(
        nextWeight = planned?.nextSessionTargetWeight,
        nextReps = planned?.nextSessionTargetReps,
        nextRpe = planned?.nextSessionTargetRpe,
        prescribedWeight = slot.targetWeight,
        strategy = strategy,
        periodization = periodization
    )
}

internal fun parseRpeAuto(json: String?, jsonParser: Json): ProgressionStrategy.RpeAuto? = json
    ?.takeIf { it.isNotBlank() }
    ?.let {
        // Second decode is not redundant: rows written before ProgressionStrategy became a
        // sealed hierarchy hold a bare RpeAuto with no discriminator, and the polymorphic
        // decoder rejects them. Today's loader reads those rows, so the export must too.
        (runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }.getOrNull()
            ?: runCatching { jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(it) }.getOrNull())
            as? ProgressionStrategy.RpeAuto
    }
