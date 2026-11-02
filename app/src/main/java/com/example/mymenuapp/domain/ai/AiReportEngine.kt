package com.example.mymenuapp.domain.ai

import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.RpeAdherence
import com.example.mymenuapp.domain.RpeAdherenceCalculator
import java.time.temporal.ChronoUnit
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatWeight
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Half-against-half e1RM trend and its noise band, shared by the prompt and Progress (LOGIC-019). */
internal object E1rmTrendCalculator {
    /** Sessions required at each end before a direction is declared. */
    const val MIN_ENDPOINT_SESSIONS = 2

    /** Below this relative move is a plateau; one rep is ~3% of e1RM. */
    const val NOISE_BAND_PERCENT = 2.5

    /** Sessions per side at which [NOISE_BAND_PERCENT] is the band; below it the band widens. */
    const val FULL_CONFIDENCE_EDGE = 4

    enum class Direction { PROGRESS, REGRESS, FLAT }

    data class Result(
        val edge: Int,
        val firstMean: Double,
        val lastMean: Double,
        val delta: Double,
        val percent: Double,
        val bandPercent: Double
    ) {
        val direction: Direction
            get() = when {
                percent >= bandPercent -> Direction.PROGRESS
                percent <= -bandPercent -> Direction.REGRESS
                else -> Direction.FLAT
            }
    }

    /** Widened by 1/sqrt(n) for few sessions per side; floored at [NOISE_BAND_PERCENT]. */
    fun bandPercent(edge: Int): Double {
        if (edge <= 0) return NOISE_BAND_PERCENT
        val scaled = NOISE_BAND_PERCENT * kotlin.math.sqrt(FULL_CONFIDENCE_EDGE.toDouble() / edge)
        return maxOf(NOISE_BAND_PERCENT, scaled)
    }

    /** Null below two measurements: one point has nothing to compare against. */
    fun of(series: List<Double>): Result? {
        if (series.size < 2) return null
        val edge = (series.size / 2).coerceAtLeast(1)
        val firstMean = series.take(edge).average()
        val lastMean = series.takeLast(edge).average()
        val delta = lastMean - firstMean
        val percent = if (firstMean > 0.0) (delta / firstMean) * 100.0 else 0.0
        return Result(edge, firstMean, lastMean, delta, percent, bandPercent(edge))
    }
}

@Singleton
class AiReportEngine @Inject constructor(
    @Named("ironlog_json") private val jsonParser: Json,
    private val timeSource: TimeSource
) {
    constructor(jsonParser: Json) : this(
        jsonParser = jsonParser,
        timeSource = com.example.mymenuapp.di.TimeSourceModule.provideTimeSource()
    )

    // Program-level progression is not modelled; it is chosen per exercise slot.
    data class ActiveProgramContext(
        val name: String,
        val blockType: BlockType,
        val week: Int,
        val splitDescription: String? = null,   // ny
        val programId: Long? = null,
        val extendedFrequencyWeeks: Map<Int, List<LocalDate>>? = null,
        /** What the app will serve up next. Null when it cannot be resolved. */
        val nextSession: NextSession? = null
    )

    /** The session the lifter is about to do, so the model sees the prescription it comments on. */
    data class NextSession(
        val dayName: String,
        val slots: List<NextSessionSlot>
    )

    data class NextSessionSlot(
        val exerciseName: String,
        /** Resolved exactly like the Today card; null when the slot carries no target. */
        val targetDisplay: String?,
        val sets: Int,
        val progressionStrategyJson: String? = null,
        val progressionPreset: String? = null
    )

    // RPE adherence SSOT: one on-plan band (AnalyticsCalculator.RPE_ON_PLAN_BAND, 0.25 RPE) shared with AnalyticsCalculator and the CSV export.
    // Target per set via ProgressionEngine.targetRpeForSet (rule 14).
    fun resolveTargetRpe(progressionStrategyJson: String?, exerciseTargetRpe: Float?): Float {
        val fromStrategy = ProgressionStrategyParser.targetRpe(
            ProgressionStrategyParser.parseOrNull(progressionStrategyJson, jsonParser)
        )
        return fromStrategy ?: exerciseTargetRpe ?: 8.0f
    }

    /** [resolveTargetRpe] for one set, so a back-off is scored against its own target. */
    fun resolveSetTargetRpe(
        progressionStrategyJson: String?,
        exerciseTargetRpe: Float?,
        setNumber: Int
    ): Float = ProgressionEngine.targetRpeForSet(
        strategy = parseStrategy(progressionStrategyJson),
        topSetTargetRpe = resolveTargetRpe(progressionStrategyJson, exerciseTargetRpe),
        setNumber = setNumber
    )

    /** Widened by 1/sqrt(n) for few sessions per side; floored at [E1rmTrendCalculator.NOISE_BAND_PERCENT]. */
    fun noiseBandPercent(edge: Int): Double = E1rmTrendCalculator.bandPercent(edge)

    /** "1 session" rather than "1 sessions". */
    internal fun plural(count: Int, singular: String, plural: String = "${singular}s"): String =
        "$count ${if (count == 1) singular else plural}"

    private fun parseStrategy(json: String?): ProgressionStrategy.RpeAuto? =
        ProgressionStrategyParser.parseOrNull(json, jsonParser) as? ProgressionStrategy.RpeAuto

    /** Explains back-off shape so a programmed drop is not read as fatigue. */
    private fun programmingNote(
        progressionStrategyJson: String?,
        progressionPreset: String?,
        /** True only for the coming session; a finished session must not claim a back-off count. */
        isPrescription: Boolean,
    ): String {
        val strategy = parseStrategy(progressionStrategyJson)
        val preset = progressionPreset?.takeIf { it.isNotBlank() }?.let(ProgressionPreset::fromStored)
        val parts = mutableListOf<String>()
        if (ProgressionEngine.isMainLift(preset, strategy)) parts += "main lift"
        if (strategy != null && ProgressionEngine.producesBackoffs(strategy)) {
            val pct = (strategy.backoffPercentage * 100).roundToInt()
            val backoffRpe = ProgressionEngine.backoffRpe(strategy.targetRpe)
            parts += if (isPrescription) {
                "top set then ${strategy.backoffSetCount} back-off" +
                        (if (strategy.backoffSetCount == 1) "" else "s") +
                        " at ${formatPercent(pct)} / RPE ${formatRpe(backoffRpe)}"
            } else {
                "sets after the first are programmed back-offs at ~${formatPercent(pct)} / RPE ${formatRpe(backoffRpe)}"
            }
        }
        return if (parts.isEmpty()) "" else " [${parts.joinToString(" · ")}]"
    }

    // samples = (actualRpe, targetRpe) per completed set. null = no sets.
    fun computeRpeAdherence(samples: List<Pair<Float?, Float>>): RpeAdherence? =
        RpeAdherenceCalculator.compute(samples)

    private companion object {
        /** Shared strength heading; names the comparison window, not just the input. */
        const val STRENGTH_TRENDS_HEADING =
            "### STRENGTH TRENDS (mean of the first half vs the last half of daily top-set e1RM)\n" +
                "> The Progress screen in the app uses the same half-against-half comparison and noise band, " +
                "so its arrow matches this section."

        /** An exercise untrained this long drops out of the trend section. */
        const val TREND_RECENCY_DAYS = 21L

        const val WARMUP_SHARE_OF_MAX = HardSetConstants.WARMUP_SHARE_OF_MAX
        const val WARMUP_MAX_BELOW_KG = HardSetConstants.WARMUP_MAX_BELOW_KG

        /** Replaces an empty log for a session that only logged warm-ups. */
        const val NO_WORKING_SETS_LINE =
            " > No working sets logged: warm-up sets only, so this session is not scored."
    }

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", java.util.Locale.US)

    /** Sæt-tal er ikke vægt: de beholder én decimal (fx "12.0 sets"). */
    private fun Double.fmt() = String.format(java.util.Locale.US, "%.1f", this)

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: ActiveProgramContext?,
        weeklyVolume: Map<Int, WeeklyVolumeData>,
        muscleTargets: Map<com.example.mymenuapp.data.models.MuscleGroup, Int> = emptyMap(),
        baselineTargets: Map<com.example.mymenuapp.data.models.MuscleGroup, Int> = emptyMap(),
        extendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null,
        /** The date the report is written for; the running week's elapsed days derive from it. */
        today: LocalDate = timeSource.today()
    ): Pair<String, Int> {
        val resolvedToday = today
        val builder = StringBuilder()


        // PROGRAM CONTEXT (udvidet med split)
        if (activeProgram != null && MetricType.Program_CTX in config.includedMetrics) {
            builder.appendLine("### ACTIVE PROGRAM")
            builder.appendLine("- Program: ${activeProgram.name}")
            builder.appendLine("- Block: ${activeProgram.blockType.displayName} (Week ${activeProgram.week})")

            // INTENDED SPLIT
            if (!activeProgram.splitDescription.isNullOrBlank()) {
                builder.appendLine("- Split: ${activeProgram.splitDescription}")
            }
            // Stated once, up front. The document carries three different spans — the summary and
            // log cover this window, DATA QUALITY counts weeks inside it, and TRAINING FREQUENCY
            // deliberately reaches further back — and none of them used to say which was which.
            config.dateRange?.let { (from, to) ->
                builder.appendLine(
                    "- Export window: ${from.format(dateFormatter)} – ${to.format(dateFormatter)}" +
                            " (everything below covers this range unless a section says otherwise)"
                )
            }
            builder.appendLine()
        }
        if (weeklyVolume.isNotEmpty() && MetricType.Volume in config.includedMetrics) {
            builder.appendLine("### EXECUTIVE SUMMARY (Volume vs Targets)")
            builder.appendLine("> Volume = hard sets as PRIMARY mover — the same count Volume Cockpit shows and the targets are set against, so the percentages here and in the app agree.")
            builder.appendLine("> Secondary work is listed separately as \"+N.N sec\" (0.5 sets each) and is deliberately NOT folded into the percentage: a target calibrated on primary work cannot be compared against primary plus secondary.")
            builder.appendLine("> Percentages use each row's target: the baseline pro-rated to the row's window and scaled by the block week that window's sessions were logged in, so rows can be compared. The active block's multiplier applies only to the newest row and only when that row has no session yet. The list below is the unscaled baseline.")
            val windowDays = weeklyVolume.values.map { it.windowDays }.distinct()
            if (weeklyVolume.values.any { it.label != null } && windowDays.size == 1) {
                // Rows are not weeks; say so when the window is a single day.
                builder.appendLine(
                    "> Rows are ROTATIONS of ${windowDays.single()} days, not calendar weeks — this program does not run on a 7-day cycle."
                )
            }
            // One unscaled map feeds the header; each row is pro-rated to its window, scaled by
            // the block week frozen on that window's own sessions.
            val unscaledTargets = (baselineTargets.keys + muscleTargets.keys).associateWith {
                baselineTargets[it] ?: com.example.mymenuapp.data.models.getDefaultTarget(it)
            }
            // The block's current week multiplier, the same number the app scales the header with.
            val activeMultiplier = activeProgram
                ?.blockType?.weekConfig(activeProgram.week)?.volumeMultiplier
            if (unscaledTargets.isNotEmpty()) {
                val targetStr = unscaledTargets.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .joinToString(", ") { "${it.key}: ${it.value} sets" }
                builder.appendLine("> Baseline weekly targets (before block scaling): $targetStr")
            }
            val newestKey = weeklyVolume.keys.max()
            // Older rows were held against the unscaled baseline, so compliance could not be
            // compared across rows; the fallback only covers a newest row with no session yet.
            fun multiplierForWindow(key: Int, data: WeeklyVolumeData): Float? {
                volumeWindow(key, data)
                    ?.let { window -> frozenVolumeMultiplier(workouts, window) }
                    ?.let { return it }
                return activeMultiplier.takeIf { key == newestKey }
            }
            weeklyVolume.toSortedMap().forEach { (key, data) ->
                val year = key / 100
                val week = key % 100
                val rpeInfo = data.avgRpe?.let { " (Avg RPE: ${formatRpe(it)})" } ?: ""
                // Union of both roles: a muscle trained only as a secondary would otherwise
                // vanish from the week entirely, and the model would read that as untrained.
                val muscles = (data.muscleVolumes.keys + data.secondaryVolumes.keys)
                    .filter {
                        (data.muscleVolumes[it] ?: 0.0) > 0.0 ||
                                (data.secondaryVolumes[it] ?: 0.0) > 0.0
                    }
                    .sortedByDescending { data.muscleVolumes[it] ?: 0.0 }
                val stats = muscles.joinToString(", ") { muscle ->
                    val vol = data.muscleVolumes[muscle] ?: 0.0
                    // Scaled to the window this row covers. A weekly target held against an 8-day
                    // rotation is ~14% too low, and every percentage inherits the error.
                    val baselineTarget = unscaledTargets[muscle]
                        ?.takeIf { it > 0 }
                        ?.let {
                            computeEffectiveTarget(
                                muscle = muscle,
                                baseline = it,
                                volumeMultiplier = multiplierForWindow(key, data),
                                rotationDays = data.windowDays
                            )
                        }
                    val targetPart = baselineTarget?.let { " / target $it" } ?: ""
                    // Percentage on primary sets only — the population the target describes.
                    val compliancePart = if (baselineTarget != null && baselineTarget > 0) {
                        " (${formatPercent(((vol / baselineTarget) * 100).roundToInt())})"
                    } else ""
                    val sec = data.secondaryVolumes[muscle] ?: 0.0
                    val secondaryPart = if (sec > 0.0) " +${sec.fmt()} sec" else ""
                    "$muscle: ${vol.fmt()} sets$targetPart$compliancePart$secondaryPart"
                }
                val rowLabel = data.label ?: "W$week $year"
                if (stats.isNotEmpty()) builder.appendLine("- $rowLabel: $stats$rpeInfo")
            }
            // Never-primary muscles would read as neglect at 0%; call them secondary-only instead.
            val secondaryOnly = unscaledTargets.keys.filter { m ->
                (unscaledTargets[m] ?: 0) > 0 &&
                        weeklyVolume.values.all { (it.muscleVolumes[m] ?: 0.0) == 0.0 } &&
                        weeklyVolume.values.any { (it.secondaryVolumes[m] ?: 0.0) > 0.0 }
            }
            if (secondaryOnly.isNotEmpty()) {
                builder.appendLine(
                    "> Trained only as a secondary in this window, so 0% against a primary-only target: " +
                            secondaryOnly.sorted().joinToString(", ") +
                            ". Whether that needs direct work is a programming choice, not a gap in the log."
                )
            }
            builder.appendLine()
        }
        // 3.5 DATA QUALITY
        appendDataQualitySection(builder, workouts, config.dateRange, weeklyVolume)

        if (config.granularity != Granularity.Insight) {
            builder.appendLine("### TRAINING LOG")
            workouts.forEach { w ->
                val hasCompletedWork = w.exercises.any { it.sets.any { s -> s.isCompleted } }
                if (!hasCompletedWork) return@forEach

                builder.appendLine("## ${w.workout.scheduledDate.format(dateFormatter)}")
                // Frozen per-session periodization; null = old/custom session. Guard null before
                // BlockType.fromString, which defaults to ACCUMULATION.
                if (MetricType.Program_CTX in config.includedMetrics) {
                    w.workout.blockType?.let { raw ->
                        val block = BlockType.fromString(raw)
                        val weekNo = w.workout.weekInBlock
                        val week = weekNo?.let { " · Wk$it" } ?: ""
                        // The executive summary points here for the multiplier that scaled this
                        // week's target. It used to say so and then never print one, sending the
                        // model after a number the document did not contain.
                        val scaling = weekNo?.let {
                            " (volume ×${formatMultiplier(block.weekConfig(it).volumeMultiplier)})"
                        } ?: ""
                        builder.appendLine(" > Block: ${block.displayName}$week$scaling")
                    }
                }
// Conditional Recovery Info
                if (MetricType.Recovery in config.includedMetrics) {
                    val parts = listOfNotNull(
                        w.workout.sleepQuality?.let { "Sleep: $it/5" },
                        w.workout.lifeStress?.let { "Stress: $it/5" },
                        w.workout.sessionFatigueRating?.let { "Session RPE: $it/10" },
                        // AC6: post-session, unfasted. formatWeight pins Locale.US (rule 28).
                        w.workout.bodyweightKg?.let { "Bodyweight: ${formatWeight(it)} kg (post-session, unfasted)" }
                    )
                    if (parts.isNotEmpty()) {
                        builder.appendLine(" > Recovery: ${parts.joinToString(", ")}")
                    } else {
                        builder.appendLine(" > Recovery: NOT LOGGED (apply caution to volume/intensity recommendations)")
                    }
                }

                // Same population as the set log and DATA QUALITY: a warm-up is not scored, and a
                // session of warm-ups alone therefore reports no adherence at all.
                val adherenceSamples = w.exercises.flatMap { ex ->
                    val exMax = ex.sets.filter { it.isCompleted }.maxOfOrNull { it.weight } ?: 0.0
                    ex.sets.filter { isLoggedSet(it, exMax) }.map { set ->
                        set.rpe to resolveSetTargetRpe(
                            ex.exercise.progressionStrategyJson,
                            ex.exercise.targetRpe,
                            set.setNumber
                        )
                    }
                }
                if (adherenceSamples.isEmpty()) {
                    builder.appendLine(NO_WORKING_SETS_LINE)
                } else {
                    computeRpeAdherence(adherenceSamples)?.let { adh ->
                        val devPart = adh.avgDeviation?.let { " · avg ${formatSignedRpeDev(it)} vs target" } ?: ""
                        if (adh.rated == 0) {
                            builder.appendLine(" > RPE adherence: no RPE logged (0/${adh.total} sets rated)")
                        } else {
                            // Two separate facts: how well the rated sets hit target, and how much
                            // of the session was rated at all. Merging them made a logging gap look
                            // like an execution failure.
                            val coverage =
                                if (adh.rated < adh.total) " · ${adh.rated}/${adh.total} sets rated" else ""
                            builder.appendLine(
                                " > RPE adherence: ${formatPercent(adh.percent)} on-target " +
                                        "(${adh.onTarget}/${adh.rated} rated sets)$coverage$devPart"
                            )
                        }
                    }
                }
                w.exercises.forEach { ex ->
                    val exMax = ex.sets.filter { it.isCompleted }.maxOfOrNull { it.weight } ?: 0.0
                    val validSets = ex.sets.filter { isLoggedSet(it, exMax) }

                    if (validSets.isNotEmpty()) {
                        val note = programmingNote(
                            ex.exercise.progressionStrategyJson,
                            ex.exercise.progressionPreset,
                            isPrescription = false
                        )
                        builder.append("- ${ex.exerciseName}$note: ")
                        val setStrings = if (config.granularity == Granularity.Raw) {
                            validSets.map { set ->
                                val e1rm =
                                    OneRMCalculator.estimate1RM(set.weight, set.reps, set.rpe)
                                val e1rmStr = when {
                                    set.rpe != null -> " (e1RM: ${formatComputedKg(e1rm)})"
                                    // No RPE logged: estimate1RM falls back to HardSetConstants.DEFAULT_RPE.
                                    set.reps in 5..12 -> " (e1RM: ${formatComputedKg(e1rm)} assumes RPE 8)"
                                    else -> ""
                                }
                                val rpeDisplay = set.rpe?.let(::formatRpeTarget) ?: "N/A"
                                "${formatWeight(set.weight)} kg × ${set.reps} $rpeDisplay$e1rmStr"
                            }
                        } else {
                            val grouped = validSets.groupBy { Triple(it.weight, it.reps, it.rpe) }
                            grouped.map { (key, list) ->
                                val (weight, reps, rpe) = key
                                val e1rm = OneRMCalculator.estimate1RM(weight, reps, rpe)
                                val e1rmStr = when {
                                    rpe != null -> " (e1RM: ${formatComputedKg(e1rm)})"
                                    reps in 5..12 -> " (e1RM: ${formatComputedKg(e1rm)} assumes RPE 8)"
                                    else -> ""
                                }
                                val prefix = if (list.size > 1) "${list.size}x " else ""
                                val rpeDisplay = rpe?.let(::formatRpeTarget) ?: "N/A"
                                "$prefix${formatWeight(weight)} kg × $reps $rpeDisplay$e1rmStr"
                            }
                        }
                        builder.append(setStrings.joinToString(", "))
                        builder.appendLine()
                    }

                    // Set-level notes have no screen; exercise notes are the only channel.
                    if (MetricType.Notes in config.includedMetrics) {
                        ex.exercise.notes?.takeIf { it.isNotBlank() }?.let { note ->
                            builder.appendLine("  Note [${ex.exerciseName}]: \"$note\"")
                        }
                    }

                    builder.appendLine()
                }
            }
        }

        // 4.5 NEXT SESSION — the only forward-looking section. Everything above is history, and a
        // model asked what to do next had nothing but history to answer from.
        if (activeProgram?.nextSession != null && MetricType.Program_CTX in config.includedMetrics) {
            val next = activeProgram.nextSession
            builder.appendLine("### NEXT SESSION (as programmed, not yet performed)")
            builder.appendLine("- Day: ${next.dayName}")
            // One resolver for Today and this section, so the two cannot name different targets.
            builder.appendLine("> The target is the one Today shows: \"→\" is computed from the last session, everything else is the stored prescription.")
            next.slots.forEach { slot ->
                val note = programmingNote(
                    slot.progressionStrategyJson,
                    slot.progressionPreset,
                    isPrescription = true
                )
                builder.appendLine(
                    "- ${slot.exerciseName}$note: ${plural(slot.sets, "set")} · " +
                        (slot.targetDisplay ?: "no target set")
                )
            }
            builder.appendLine()
        }

        // 5. STRENGTH TRENDS
        if (MetricType.Strength_Trend in config.includedMetrics) {
            appendStrengthTrendSection(
                builder, workouts, config.strengthTrendExerciseIds,
                extendedData = extendedTrendData
            )
        }
// TRAINING FREQUENCY & REST DAYS
        if (activeProgram != null && MetricType.Program_CTX in config.includedMetrics) {
            builder.appendLine("### TRAINING FREQUENCY & REST DAYS")
            // Says so explicitly: this section ignores the export window on purpose, because
            // session frequency needs more weeks than a four-week export contains to mean
            // anything. Unlabelled, it read as a contradiction of the summary above it.
            builder.appendLine("> Deliberately wider than the export window — frequency needs more weeks than a short export holds.")

            val freqWeeks = activeProgram.extendedFrequencyWeeks
            if (freqWeeks != null && freqWeeks.isNotEmpty()) {
                val sortedWeeks = freqWeeks.toSortedMap()
                val maxDetailWeeks = 8

                val currentWeekKey = resolvedToday.let {
                    it.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                            it.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                }

                // One rest-day definition for both the per-week lines and the average.
                fun restDaysIn(weekKey: Int, days: List<LocalDate>): Int {
                    val daysTrained = days.map { it.dayOfWeek }.toSet().size
                    val daysElapsed =
                        if (weekKey == currentWeekKey) resolvedToday.dayOfWeek.value else 7
                    return (daysElapsed - daysTrained).coerceAtLeast(0)
                }

                val totalSessions = sortedWeeks.values.sumOf { it.size }
                val totalRestDays = sortedWeeks.entries.sumOf { (key, days) ->
                    restDaysIn(key, days)
                }
                sortedWeeks.toList().takeLast(maxDetailWeeks).forEach { (key, days) ->
                    val year = key / 100
                    val week = key % 100
                    val sessions = days.size
                    val daysTrained = days.map { it.dayOfWeek }.sorted().toSet()
                    val isCurrentWeek = key == currentWeekKey
                    val restDays = restDaysIn(key, days)
                    val dayNames = when {
                        daysTrained.isEmpty() && isCurrentWeek -> "NO SESSIONS YET"
                        daysTrained.isEmpty() -> "MISSED WEEK"
                        else -> daysTrained.joinToString(", ") { dayOfWeekAbbreviation(it) }
                    }
                    val suffix = if (isCurrentWeek) " (in progress)" else ""
                    builder.appendLine(
                        "- W$week $year: ${plural(sessions, "session")} ($dayNames) – " +
                                "${plural(restDays, "rest day")}$suffix"
                    )
                }
                if (sortedWeeks.size > maxDetailWeeks) {
                    val completedWeeks = sortedWeeks.filterKeys { it != currentWeekKey }
                    val averageWeeks = if (completedWeeks.isNotEmpty()) completedWeeks else sortedWeeks
                    val avgSessions = averageWeeks.values.sumOf { it.size }.toFloat() / averageWeeks.size
                    val avgRestDays = averageWeeks.entries.sumOf { (key, days) ->
                        restDaysIn(key, days)
                    }.toFloat() / averageWeeks.size
                    builder.appendLine("- Average over ${averageWeeks.size} weeks: %.1f sessions/week – %.1f rest days/week".format(java.util.Locale.US, avgSessions, avgRestDays))
                }
            } else {
                builder.appendLine("- Insufficient training data for frequency analysis.")
            }
            builder.appendLine()
        }

        // INSTRUCTIONS FOR MACHINE-READABLE ADJUSTMENTS
        builder.appendLine("### INSTRUCTIONS FOR COACHING & PLAN ADJUSTMENTS")
        builder.appendLine("- DIRECTIVE (ANTI-SLOP): Provide strictly objective, concise, data-driven analysis. Prohibit all motivational fluff, conversational filler, generic platitudes, cheerleading, and vague generalities. Every conclusion must be directly grounded in the recorded weights, sets, e1RM trends, RPE adherence, and recovery metrics above.")
        builder.appendLine("- ACTIONABLE RECOMMENDATIONS: If you recommend concrete program adjustments (e.g. deloading a plateaued lift, adjusting sets/volume, or swapping an exercise), format them as a valid `ironlog-patch` JSON block at the very end of your response:")
        builder.appendLine("```json:ironlog-patch")
        builder.appendLine("""{
  "version": 1,
  "summary": "Short summary of adjustments",
  "actions": [
    {
      "type": "ADJUST_TARGET",
      "day": "Day name",
      "exercise": "Exercise name",
      "targetWeightKg": 97.5,
      "targetRpe": 8.0,
      "reason": "Deload / target adjustment reason"
    },
    {
      "type": "ADJUST_SETS",
      "day": "Day name",
      "exercise": "Exercise name",
      "targetSets": 3,
      "reason": "Volume adjustment reason"
    },
    {
      "type": "SWAP_EXERCISE",
      "day": "Day name",
      "currentExercise": "Current exercise name",
      "replacementExercise": "Replacement exercise name",
      "reason": "Substitution reason"
    }
  ]
}""")
        builder.appendLine("```")
        builder.appendLine("This block allows the athlete to import and apply your program recommendations directly with 1 click in IronLog.")
        builder.appendLine()

        val prompt = builder.toString()
        return prompt to (prompt.length / 4.0).roundToInt()
    }

    private fun dayOfWeekAbbreviation(day: java.time.DayOfWeek): String = when (day) {
        java.time.DayOfWeek.MONDAY -> "Mon"
        java.time.DayOfWeek.TUESDAY -> "Tue"
        java.time.DayOfWeek.WEDNESDAY -> "Wed"
        java.time.DayOfWeek.THURSDAY -> "Thu"
        java.time.DayOfWeek.FRIDAY -> "Fri"
        java.time.DayOfWeek.SATURDAY -> "Sat"
        java.time.DayOfWeek.SUNDAY -> "Sun"
    }

    /** The dates a volume row covers: a rotation starts at its key, an ISO week at its Monday. */
    private fun volumeWindow(key: Int, data: WeeklyVolumeData): ClosedRange<LocalDate>? {
        if (data.label != null) {
            val start = runCatching { LocalDate.ofEpochDay(key.toLong()) }.getOrNull()
                ?: return null
            return start..start.plusDays((data.windowDays - 1).coerceAtLeast(0).toLong())
        } else {
            val year = key / 100
            val week = key % 100
            if (week !in 1..53) return null
            val monday = runCatching {
                LocalDate.of(year, 1, 4)
                    .with(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR, week.toLong())
                    .with(java.time.temporal.ChronoField.DAY_OF_WEEK, 1L)
            }.getOrNull() ?: return null
            val sameWeek = monday.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) == year &&
                monday.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR) == week
            if (!sameWeek) return null
            return monday..monday.plusDays(6)
        }
    }

    /** The volume multiplier of the newest session inside [window]; null when none carries one. */
    private fun frozenVolumeMultiplier(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        window: ClosedRange<LocalDate>
    ): Float? = workouts
        .filter { it.workout.scheduledDate in window }
        .sortedByDescending { it.workout.scheduledDate }
        .firstNotNullOfOrNull { w ->
            val week = w.workout.weekInBlock ?: return@firstNotNullOfOrNull null
            val raw = w.workout.blockType ?: return@firstNotNullOfOrNull null
            BlockType.fromString(raw).weekConfig(week).volumeMultiplier
        }

    private fun appendStrengthTrendSection(
        builder: StringBuilder,
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        ids: Set<Long>,
        extendedData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    ) {
        if (ids.isEmpty()) return // Strenge filtrering: Ingen øvelser valgt -> udelad sektionen helt

        val nameLookup = workouts
            .flatMap { it.exercises }
            .associate { it.exercise.exerciseId to it.exerciseName }

        // Start altid med fallback
        val fallbackData: MutableMap<Long, List<Pair<LocalDate, Double>>> =
            buildTrendFromWorkouts(
                workouts,
                ids
            ).mapValuesTo(mutableMapOf()) { (_, v) -> v.toList() }

        if (!extendedData.isNullOrEmpty()) {
            extendedData.filterKeys { it in ids }.forEach { (id, points) ->
                fallbackData[id] = points
            }
        }

        if (fallbackData.isEmpty()) return

        // Drop lifts untrained recently; they remain visible as absences in TRAINING LOG.
        // Measured from the newest session in the export.
        val newestLogged = fallbackData.values.flatten().maxOfOrNull { it.first }
        val staleBefore = newestLogged?.minusDays(TREND_RECENCY_DAYS)
        val stale = mutableListOf<String>()
        if (staleBefore != null) {
            fallbackData.entries.removeAll { (exId, points) ->
                val last = points.maxOfOrNull { it.first }
                val isStale = last != null && last < staleBefore
                if (isStale) {
                    stale += "${nameLookup[exId] ?: "Exercise $exId"} (last $last)"
                }
                isStale
            }
        }

        if (fallbackData.isEmpty()) {
            builder.appendLine(STRENGTH_TRENDS_HEADING)
            builder.appendLine("- No exercise trained within the last $TREND_RECENCY_DAYS days of this window.")
            builder.appendLine()
            return
        }

        builder.appendLine(STRENGTH_TRENDS_HEADING)
        if (stale.isNotEmpty()) {
            // Named rather than silently omitted: "you stopped using this" is itself a finding,
            // and a coach that cannot see the omission cannot ask about it.
            builder.appendLine(
                "> Not trended (no session in the last $TREND_RECENCY_DAYS days): ${stale.sorted().joinToString(", ")}"
            )
        }
        // Sorted by display name, which now carries the brand — so the two Leg Presses land next
        // to each other and the reader can see they are different machines rather than one
        // exercise whose numbers jump. Insertion order put them anywhere.
        fallbackData.entries
            .sortedBy { nameLookup[it.key] ?: "Exercise ${it.key}" }
            .forEach { (exId, points) ->
            val name = nameLookup[exId] ?: "Exercise $exId"

            // Aggregér pr. dag
            val daily = points.groupBy { it.first }
                .mapValues { (_, list) -> list.maxOf { it.second } }
                .entries.sortedBy { it.key }

            if (daily.size >= 2) {
                // Half against half over the export's own window; the same verdict Progress shows.
                val trend = E1rmTrendCalculator.of(daily.map { it.value })!!
                val edge = trend.edge
                val firstWindow = daily.take(edge)
                val lastWindow = daily.takeLast(edge)
                val firstVal = trend.firstMean
                val lastVal = trend.lastMean
                val diff = trend.delta
                val pct = trend.percent

                // An e1RM with RPE at one endpoint and without it at the other is not a like-for-like move.
                val isFirstLogged = firstWindow.any {
                    isRpeLoggedForExerciseOnDate(workouts, exId, it.key)
                }
                val isLastLogged = lastWindow.any {
                    isRpeLoggedForExerciseOnDate(workouts, exId, it.key)
                }

                val consistencyFlag = if (isFirstLogged != isLastLogged) {
                    " [MIXED RPE SOURCES: Compare with caution]"
                } else {
                    ""
                }

                // Under four sessions the window collapses to first-vs-last; emit no verdict.
                if (edge < E1rmTrendCalculator.MIN_ENDPOINT_SESSIONS) {
                    builder.appendLine(
                        "- $name: ${formatComputedKg(firstVal)} → ${formatComputedKg(lastVal)} kg " +
                                "(${plural(daily.size, "session")} — too few to call a trend; " +
                                "needs ${E1rmTrendCalculator.MIN_ENDPOINT_SESSIONS * 2}+)" +
                                consistencyFlag
                    )
                    return@forEach
                }

                // Relative band, widened per side and printed exactly as applied.
                val band = trend.bandPercent
                val arrow = when (trend.direction) {
                    E1rmTrendCalculator.Direction.PROGRESS -> "↑ PROG"
                    E1rmTrendCalculator.Direction.REGRESS -> "↓ REGRESS"
                    E1rmTrendCalculator.Direction.FLAT -> "→ PLATEAU (within ±${formatPercent(band)} noise)"
                }

                builder.appendLine(
                    "- $name: ${formatComputedKg(firstVal)} → ${formatComputedKg(lastVal)} kg " +
                            "$arrow (${formatComputedKg(diff)} kg, ${formatPercent(pct)}) " +
                            "[mean of first $edge vs last $edge of ${daily.size} sessions]" +
                            consistencyFlag
                )
            } else if (daily.size == 1) {
                builder.appendLine("- $name: ${formatComputedKg(daily.first().value)} kg (single data point, no trend yet)")
            }
        }
        builder.appendLine()
    }

    private fun isRpeLoggedForExerciseOnDate(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        exerciseId: Long,
        date: LocalDate
    ): Boolean {
        return workouts.any { w ->
            w.workout.scheduledDate == date &&
                    w.exercises.any { ex ->
                        if (ex.exercise.exerciseId != exerciseId) return@any false
                        val completedSets = ex.sets.filter { it.isCompleted }
                        completedSets.isNotEmpty() && completedSets.all { it.rpe != null }
                    }
        }
    }

    private fun appendDataQualitySection(
        builder: StringBuilder,
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        dateRange: Pair<LocalDate, LocalDate>?,
        volume: Map<Int, WeeklyVolumeData>,
    ) {
        // Same population the set log prints: one rule, counted once.
        val loggedSets = workouts.flatMap { w ->
            w.exercises.flatMap { ex ->
                val exMax = ex.sets.filter { it.isCompleted }.maxOfOrNull { it.weight } ?: 0.0
                ex.sets.filter { isLoggedSet(it, exMax) }
            }
        }

        val totalSets = loggedSets.size
        val setsWithRpe = loggedSets.count { it.rpe != null }
        val rpePercent = if (totalSets > 0) (setsWithRpe * 100) / totalSets else 0

        builder.appendLine("### DATA QUALITY")
        builder.appendLine("- Sets logged: $totalSets")
        builder.appendLine("- Sets with RPE: $setsWithRpe/$totalSets (${formatPercent(rpePercent)})")

        if (rpePercent < 70 && totalSets > 5) {
            builder.appendLine("⚠ WARNING: Low RPE coverage. e1RM estimates are unreliable for sets without RPE.")
        }

        // Counted in the same unit the volume rows above use. Reporting "weeks with sessions"
        // under a table of rotations left two different periods called the same thing again.
        val rotationDays = volume.values.firstOrNull { it.label != null }?.windowDays
        if (rotationDays != null) {
            // Most rotations overlapping the window: starts in [from-L+1, to] are (to-from)+L days,
            // one start per L days, so ceil((days+L)/L). The numerator counts overlap the same way.
            val spanned = dateRange?.let { (from, to) ->
                ((ChronoUnit.DAYS.between(from, to) + 2L * rotationDays - 1) / rotationDays).toInt()
            }
            // Rotation keys are the rotation's first epoch day.
            val logged = dateRange?.let { (from, to) ->
                volume.keys.count { key ->
                    key.toLong() in (from.toEpochDay() - rotationDays + 1)..to.toEpochDay()
                }
            } ?: volume.size
            val denominator = spanned?.let { "/$it" } ?: ""
            builder.appendLine(
                "- Rotations with logged sessions: $logged$denominator ($rotationDays-day rotations)"
            )
            builder.appendLine()
            return
        }

        dateRange?.let { (rangeStart, rangeEnd) ->
            // The numerator counts distinct ISO weeks, so the denominator must too. Aligning
            // the start to its Monday reproduces the old ISO-week arithmetic (Thu -> Tue is two
            // weeks, not one) while still crossing a year boundary correctly.
            val firstWeekMonday = rangeStart.minusDays((rangeStart.dayOfWeek.value - 1).toLong())
            val totalWeeks = (ChronoUnit.WEEKS.between(firstWeekMonday, rangeEnd) + 1)
                .toInt()
                .coerceAtLeast(1)
            val weeksWithData = workouts
                .map { it.workout.scheduledDate }
                .distinctBy { d ->
                    d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                            d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                }
                .size

            builder.appendLine("- Weeks with logged sessions: $weeksWithData/$totalWeeks")

            if (weeksWithData < totalWeeks * 0.6 && totalWeeks >= 4) {
                builder.appendLine("⚠ WARNING: Significant gaps in training log. Trend analysis may be misleading.")
            }
        }
        builder.appendLine()
    }

    /** The report's one definition of a logged set: the set log, DATA QUALITY and the CSV export use it. */
    fun isLoggedSet(set: SetInput, exMax: Double): Boolean =
        isLoggedSet(set.isCompleted, set.weight, exMax)

    /** [isLoggedSet] for a joined export row, which is not a [SetInput]. */
    fun isLoggedSet(isCompleted: Boolean, weight: Double, exMax: Double): Boolean =
        isCompleted &&
            (weight >= exMax * WARMUP_SHARE_OF_MAX || weight == 0.0 || exMax < WARMUP_MAX_BELOW_KG)

    private fun buildTrendFromWorkouts(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        ids: Set<Long>
    ): MutableMap<Long, MutableList<Pair<LocalDate, Double>>> {
        val acc = mutableMapOf<Long, MutableList<Pair<LocalDate, Double>>>()
        if (ids.isEmpty()) return acc // Strenge filtrering: tom mængde returnerer tom kilde

        workouts.forEach { w ->
            w.exercises.forEach { ex ->
                if (ex.exercise.exerciseId !in ids) return@forEach
                val exMax = ex.sets.filter { it.isCompleted }.maxOfOrNull { it.weight } ?: 0.0
                val maxE1rm = ex.sets
                    // Same rep ceiling the extended (DB-side) trend applies, so the two sources
                    // of this exact number cannot disagree about which sets count.
                    .filter {
                        it.isCompleted &&
                                !HardSetConstants.isWarmup(it.weight, exMax) &&
                                it.reps in 1..OneRMCalculator.E1RM_RELIABLE_REP_CEILING
                    }
                    .maxOfOrNull { set ->
                        OneRMCalculator.estimate1RM(
                            set.weight,
                            set.reps,
                            set.rpe
                        )
                    } ?: 0.0
                if (maxE1rm > 0) {
                    acc.getOrPut(ex.exercise.exerciseId) { mutableListOf() }
                        .add(w.workout.scheduledDate to maxE1rm)
                }
            }
        }
        return acc
    }

}
