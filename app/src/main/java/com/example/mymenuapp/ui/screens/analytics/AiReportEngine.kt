package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import java.time.temporal.ChronoUnit
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class AiReportEngine @Inject constructor(
    @Named("ironlog_json") private val jsonParser: Json
) {

    // `scheme` was removed here, not just from the prompt. It carried
    // `program.progressionScheme`, which no screen in the app can assign: the builder's
    // PROGRESSION MODEL card was a heading with no control in it, and progression is chosen
    // per exercise in its row menu. So every program handed the model the same word —
    // "RPE-based" via WorkoutSessionViewModel's fallback, or a bare space via this one.
    //
    // Keeping the field and dropping the line would have left the next reader a plausible
    // source to wire back up. The honest statement is that the app does not currently know a
    // program-level scheme. Deriving one from the exercises' progression_preset spread is the
    // real fix and is a separate piece of work: it has to decide what a mixed program is
    // called. Recorded as B4b in docs/builder-sheets-audit.md.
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

    /**
     * The session the lifter is about to do.
     *
     * The export was entirely retrospective: it said what had been done and never what was
     * programmed, so a model asked "what should I do on Monday" had to invent the prescription it
     * was commenting on.
     */
    data class NextSession(
        val dayName: String,
        val slots: List<NextSessionSlot>
    )

    data class NextSessionSlot(
        val exerciseName: String,
        val sets: Int,
        val reps: Int,
        val rpe: Float?,
        val weightKg: Double?,
        /** True when the weight came from the last session's computed target rather than the slot. */
        val weightIsProgressed: Boolean,
        val progressionStrategyJson: String? = null,
        val progressionPreset: String? = null
    )

    // SSOT for RPE adherence — EXACT-match semantics mirroring AnalyticsCalculator
// (abs(dev) < 0.001f = on-target; sets without RPE count in the denominator only).
// Consumed by BOTH the prompt (generatePrompt) and the CSV export
// (AiExportViewModel) so prompt / CSV / calculator can never diverge.
    data class RpeAdherence(
        /** On-target share of the sets that CARRY an RPE — an execution figure. */
        val percent: Int,
        val onTarget: Int,
        /** Sets with an RPE. The denominator behind [percent]. */
        val rated: Int,
        /** All completed manual sets, rated or not. */
        val total: Int,
        val avgDeviation: Float?
    )

    // Target source mirrors AnalyticsCalculator: strategy.targetRpe ?: exercise.targetRpe ?: 8.0f.
    fun resolveTargetRpe(progressionStrategyJson: String?, exerciseTargetRpe: Float?): Float {
        val fromStrategy = progressionStrategyJson
            ?.takeIf { it.isNotBlank() }
            ?.let { json ->
                (runCatching { jsonParser.decodeFromString<ProgressionStrategy>(json) }
                    .getOrNull() as? ProgressionStrategy.RpeAuto)?.targetRpe
            }
        return fromStrategy ?: exerciseTargetRpe ?: 8.0f
    }

    private fun parseStrategy(json: String?): ProgressionStrategy.RpeAuto? = json
        ?.takeIf { it.isNotBlank() }
        ?.let {
            runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }
                .getOrNull() as? ProgressionStrategy.RpeAuto
        }

    /**
     * How this slot is programmed, in the words the numbers need to be read with.
     *
     * Without it a main lift's second set looks like a collapse: "135.0kg×3 @8.5, 112.5kg×4 @7.0"
     * is a 22.5kg drop to a model that has not been told back-offs exist, and reads as fatigue
     * rather than as the prescription being followed exactly. Derived from the slot's own strategy
     * rather than stated as a blanket note, because it differs per exercise — accessories run
     * straight sets and get no such line.
     */
    private fun programmingNote(
        progressionStrategyJson: String?,
        progressionPreset: String?,
        /**
         * True only where the strategy IS the live prescription — the coming session.
         *
         * A finished session must not claim a back-off COUNT. The strategy on a historical row is
         * whatever was stored on it, and on the three oldest sessions in a real export it said
         * "1 back-off" beside a line listing two: the document contradicted itself inside a single
         * line. The count is already visible in the sets; asserting it again can only ever add a
         * way to be wrong. The percentage and RPE are safe, because they describe the shape of a
         * back-off rather than how many were prescribed.
         */
        isPrescription: Boolean,
    ): String {
        val strategy = parseStrategy(progressionStrategyJson)
        val preset = progressionPreset?.let {
            runCatching { ProgressionPreset.valueOf(it) }.getOrNull()
        }
        val parts = mutableListOf<String>()
        if (ProgressionEngine.isMainLift(preset, strategy)) parts += "main lift"
        if (strategy != null && ProgressionEngine.producesBackoffs(strategy)) {
            val pct = (strategy.backoffPercentage * 100).roundToInt()
            val backoffRpe = ProgressionEngine.backoffRpe(strategy.targetRpe)
            parts += if (isPrescription) {
                "top set then ${strategy.backoffSetCount} back-off" +
                        (if (strategy.backoffSetCount == 1) "" else "s") +
                        " at $pct% / RPE ${backoffRpe.fmt()}"
            } else {
                "sets after the first are programmed back-offs at ~$pct% / RPE ${backoffRpe.fmt()}"
            }
        }
        return if (parts.isEmpty()) "" else " [${parts.joinToString(" · ")}]"
    }

    // samples = (actualRpe, targetRpe) per completed manual set. null = no manual sets.
    fun computeRpeAdherence(samples: List<Pair<Float?, Float>>): RpeAdherence? {
        if (samples.isEmpty()) return null
        var onTarget = 0
        var sumDev = 0.0
        var devSamples = 0
        samples.forEach { (actual, target) ->
            actual?.let { rpe ->
                val signed = rpe - target
                sumDev += signed
                devSamples++
                if (kotlin.math.abs(signed) < 0.001f) onTarget++
            }
        }
        // Denominator is the RATED sets, not every set. Counting unrated sets against the
        // percentage capped a lifter who logs RPE on half their work at 50% adherence however
        // perfectly they hit target — and the prompt reported that to the model as poor
        // execution rather than as partial logging. Coverage is reported separately.
        return RpeAdherence(
            percent = if (devSamples > 0) (onTarget * 100) / devSamples else 0,
            onTarget = onTarget,
            rated = devSamples,
            total = samples.size,
            avgDeviation = if (devSamples > 0) (sumDev / devSamples).toFloat() else null
        )
    }

    private companion object {
        /**
         * Sessions required at EACH end before a direction is declared.
         *
         * One per side is a first-vs-last comparison — a single bad day at either end decides
         * the whole verdict. Two per side means a trend needs four sessions to be called at all.
         */
        const val MIN_ENDPOINT_SESSIONS = 2

        /**
         * The strength section's heading, written once because it was written twice and only one
         * of the two would have been corrected.
         *
         * It said "(Max e1RM)" while the method note on every line below it said
         * "[mean of first N vs last N]". The values ARE daily maxima, but what is compared is the
         * mean of them, so the heading described neither the input nor the comparison.
         *
         * The second line exists because the Analytics screen answers a DIFFERENT question with
         * the same words: it compares this period against the one before it, while this compares
         * the start of the export window against its end. Same arithmetic, different windows —
         * and a model handed both without being told would read the two numbers as a
         * contradiction rather than as two questions.
         */
        const val STRENGTH_TRENDS_HEADING =
            "### STRENGTH TRENDS (mean of daily top-set e1RM, start vs end of this window)\n" +
                "> The app's Analytics screen compares this period against the PREVIOUS one, so " +
                "its figure answers a different question and will differ."

        /**
         * Below this the move is called a plateau. Relative because one rep is worth ~3% of
         * e1RM regardless of the load, so a fixed kilo band means different things on a 150kg
         * bench and a 40kg raise.
         */
        const val NOISE_BAND_PERCENT = 2.5

        /**
         * How long an exercise may go untrained before it drops out of the trend section.
         *
         * Three weeks is two to three rotations on this program, so a lift that is simply on a
         * long rotation never falls out, while one that has actually been dropped does. Measured
         * against the newest session in the export, not against today.
         */
        const val TREND_RECENCY_DAYS = 21L
    }

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private fun Double.fmt() = String.format(java.util.Locale.US, "%.1f", this)
    private fun Float.fmt() = String.format(java.util.Locale.US, "%.1f", this)

    /**
     * Volume multipliers need two decimals, because one is not enough to tell them apart.
     *
     * Intensification week 2 is 1.05, and at one decimal that prints "1.0" — the document told the
     * model the week was unscaled when volume was actually up 5%. Rounding down was not obvious
     * either: 1.05f is stored as 1.04999995, so "%.1f" goes to 1.0 rather than 1.1.
     */
    private fun Float.fmtMultiplier() = String.format(java.util.Locale.US, "%.2f", this)

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: ActiveProgramContext?,
        weeklyVolume: Map<Int, WeeklyVolumeData>,
        muscleTargets: Map<com.example.mymenuapp.data.models.MuscleGroup, Int> = emptyMap(),
        baselineTargets: Map<com.example.mymenuapp.data.models.MuscleGroup, Int> = emptyMap(),
        extendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    ): Pair<String, Int> {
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
        //EXECUTIVE SUMMARY
        // K31 lukket (float ≠ "hard sets") + compliance % per muskel.
        if (weeklyVolume.isNotEmpty() && MetricType.Volume in config.includedMetrics) {
            builder.appendLine("### EXECUTIVE SUMMARY (Weekly Volume vs Targets)")
            builder.appendLine("> Volume units = hard sets where the muscle is a PRIMARY mover. This is the same count the app's own weekly heatmap shows, and the count the targets are set against, so the percentages here and in the app agree.")
            builder.appendLine("> Secondary involvement is reported separately as \"+N.N sec\" (0.5 sets each) and is deliberately NOT folded into the percentage — a target calibrated on primary work cannot be compared against primary plus secondary.")
            builder.appendLine("> Percentages are vs the baseline weekly targets listed below (before block scaling), scaled to the length of each row's window. Each session's Block line carries the volume multiplier that applied that week.")
            val windowDays = weeklyVolume.values.map { it.windowDays }.distinct()
            if (weeklyVolume.values.any { it.label != null } && windowDays.size == 1) {
                builder.appendLine(
                    "> Rows are ROTATIONS of ${windowDays.single()} days, not calendar weeks — this program does not run on a 7-day cycle, and bucketing it by week put two upper-body days in one row and one in the next."
                )
            }
            // ONE map feeds the header and every week line. They used to be read from two
            // different sources — the header from muscleTargets (this week's block-scaled figure)
            // and the lines from baselineTargets — while the note above claimed both were
            // baseline. Only BACK made it visible: at Intensification Wk2's ×1.05,
            // round(11 × 1.05) = 12 while every other muscle rounded back to itself, so the
            // document said "BACK: 12 sets" above a table that measured against 11. In an
            // Accumulation Wk4 export (×1.50) every row would have disagreed.
            //
            // The header could not be right in any case: one scaled number cannot be the target
            // for a table spanning four weeks that each had a different multiplier.
            val effectiveTargets = (baselineTargets.keys + muscleTargets.keys).associateWith {
                baselineTargets[it] ?: muscleTargets[it] ?: 0
            }
            if (effectiveTargets.isNotEmpty()) {
                val targetStr = effectiveTargets.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .joinToString(", ") { "${it.key}: ${it.value} sets" }
                builder.appendLine("> Baseline weekly targets (before block scaling): $targetStr")
            }
            weeklyVolume.toSortedMap().forEach { (key, data) ->
                val year = key / 100
                val week = key % 100
                val rpeInfo = data.avgRpe?.let { " (Avg RPE: ${it.fmt()})" } ?: ""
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
                    val baselineTarget = effectiveTargets[muscle]
                        ?.takeIf { it > 0 }
                        ?.let { RotationCalculator.scaleWeeklyTarget(it, data.windowDays) }
                    val targetPart = baselineTarget?.let { " / target $it" } ?: ""
                    // Percentage on primary sets only — the population the target describes.
                    val compliancePart = if (baselineTarget != null && baselineTarget > 0) {
                        " (${((vol / baselineTarget) * 100).roundToInt()}%)"
                    } else ""
                    val sec = data.secondaryVolumes[muscle] ?: 0.0
                    val secondaryPart = if (sec > 0.0) " +${sec.fmt()} sec" else ""
                    "$muscle: ${vol.fmt()} sets$targetPart$compliancePart$secondaryPart"
                }
                val rowLabel = data.label ?: "W$week $year"
                if (stats.isNotEmpty()) builder.appendLine("- $rowLabel: $stats$rpeInfo")
            }
            // A muscle that is never a primary in this window shows "0.0 sets / target N (0%)"
            // in every single week, which reads as neglect and invites a recommendation to add
            // direct work for something that IS being trained — just never as the prime mover.
            // Forearms did exactly this: 0% for three weeks running beside "+1.5 sec".
            val secondaryOnly = effectiveTargets.keys.filter { m ->
                (effectiveTargets[m] ?: 0) > 0 &&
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

        val globalMaxMap = calculateGlobalMax(workouts)
        if (config.granularity != Granularity.Insight) {
            builder.appendLine("### TRAINING LOG")
            workouts.forEach { w ->
                val hasCompletedWork = w.exercises.any { it.sets.any { s -> s.isCompleted } }
                if (!hasCompletedWork) return@forEach

                builder.appendLine("## ${w.workout.scheduledDate.format(dateFormatter)}")
// Per-session frozen periodization (Pakke B): the block/week this session was
// actually logged under — survives later program advances/deletes, so a 12-week
// export spanning ACCUMULATION->INTENSIFICATION attributes each session correctly.
// Gated behind Program_CTX (it IS program context). Null = old/custom session ->
// line omitted (honest "unknown"). Guard null BEFORE BlockType.fromString:
// fromString(null) falls back to ACCUMULATION, which would mislabel old sessions.
                if (MetricType.Program_CTX in config.includedMetrics) {
                    w.workout.blockType?.let { raw ->
                        val block = BlockType.fromString(raw)
                        val weekNo = w.workout.weekInBlock
                        val week = weekNo?.let { " · Wk$it" } ?: ""
                        // The executive summary points here for the multiplier that scaled this
                        // week's target. It used to say so and then never print one, sending the
                        // model after a number the document did not contain.
                        val scaling = weekNo?.let {
                            " (volume ×${block.weekConfig(it).volumeMultiplier.fmtMultiplier()})"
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
                        // AC6: measured after training, so it moves with hydration and food.
                        // Said plainly here rather than left for the model to assume, because a
                        // model handed a bare weight series will read 1.5 kg of water as a trend.
                        // `.fmt()` rather than a bare `"%.1f".format(it)`: without an explicit
                        // locale, String.format follows the *device's*, not this report's. On a
                        // Danish phone that printed "116,4" into a document where every other
                        // weight reads "152.5" — two number systems handed to a language model
                        // as fact, with nothing to say which is which. Third time this class of
                        // bug has landed here; see CLAUDE.md rule 28.
                        w.workout.bodyweightKg?.let { "Bodyweight: ${it.fmt()} kg (post-session, unfasted)" }
                    )
                    if (parts.isNotEmpty()) {
                        builder.appendLine(" > Recovery: ${parts.joinToString(", ")}")
                    } else {
                        builder.appendLine(" > Recovery: NOT LOGGED (apply caution to volume/intensity recommendations)")
                    }
                }

                val adherenceSamples = w.exercises.flatMap { ex ->
                    val target = resolveTargetRpe(ex.exercise.progressionStrategyJson, ex.exercise.targetRpe)
                    ex.sets.filter { it.isCompleted && !it.isAutoGenerated }.map { it.rpe to target }
                }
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
                            " > RPE adherence: ${adh.percent}% on-target " +
                                    "(${adh.onTarget}/${adh.rated} rated sets)$coverage$devPart"
                        )
                    }
                }
                w.exercises.forEach { ex ->
                    val exMax = globalMaxMap[ex.exercise.exerciseId] ?: 0.0
                    val validSets = ex.sets.filter {
                        it.isCompleted && (it.weight >= (exMax * 0.4) || it.weight == 0.0 || exMax < 15.0)
                    }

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
                                    set.rpe != null -> " (e1RM: ${e1rm.fmt()})"
                                    // No RPE was logged, so estimate1RM assumed zero reps in
                                    // reserve — that is RPE 10, not 9. The label used to claim 9
                                    // while the arithmetic said 10.
                                    set.reps in 5..12 -> " (e1RM: ${e1rm.fmt()} assumes RPE10)"
                                    else -> ""
                                }
                                val rpeDisplay = set.rpe?.fmt() ?: "N/A"
                                "${set.weight.fmt()}kg×${set.reps} @$rpeDisplay$e1rmStr"
                            }
                        } else {
                            val grouped = validSets.groupBy { Triple(it.weight, it.reps, it.rpe) }
                            grouped.map { (key, list) ->
                                val (weight, reps, rpe) = key
                                val e1rm = OneRMCalculator.estimate1RM(weight, reps, rpe)
                                val e1rmStr = when {
                                    rpe != null -> " (e1RM: ${e1rm.fmt()})"
                                    reps in 5..12 -> " (e1RM: ${e1rm.fmt()} assumes RPE10)"
                                    else -> ""
                                }
                                val prefix = if (list.size > 1) "${list.size}x " else ""
                                val rpeDisplay = rpe?.fmt() ?: "N/A"
                                "$prefix${weight.fmt()}kg×$reps @$rpeDisplay$e1rmStr"
                            }
                        }
                        builder.append(setStrings.joinToString(", "))
                        builder.appendLine()
                    }

                    // ── Qualitative context (gated behind Notes metric) ──────────
                    //
                    // AC1: the set-level half of this block is gone. It filtered on
                    // `SetInput.note`, a column no screen in the app could ever write —
                    // so the line it produced was unreachable, and the model was being
                    // offered a category of evidence that could not exist. The exercise
                    // note below is the real channel: the log screen's row menu writes it
                    // (Add Notes / Edit Notes), and the builder writes it too.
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
            if (next.slots.any { it.weightIsProgressed }) {
                // The flag behind this is `nextSessionTargetWeight != null` — "the app worked out
                // a number for this lift", not "the number went up". It was labelled
                // "(progressed)", which a model reads as an increase. On 2026-08-10 all six lifts
                // in this section were marked that way and every one of them had HELD: the lifter
                // had come in under the prescription, and a HOLD keeps the prescription. One word
                // in a document handed to a model as fact.
                builder.appendLine("> Weights marked (computed) are what the app worked out from the last time the lift was trained — which may be an increase, or an unchanged prescription the lifter did not reach. The rest are the program's stored weight and may be stale.")
            }
            next.slots.forEach { slot ->
                val note = programmingNote(
                    slot.progressionStrategyJson,
                    slot.progressionPreset,
                    isPrescription = true
                )
                val rpe = slot.rpe?.let { " @${it.fmt()}" } ?: ""
                val weight = slot.weightKg?.takeIf { it > 0.0 }?.let {
                    " · ${it.fmt()}kg" + if (slot.weightIsProgressed) " (computed)" else ""
                } ?: " · weight not set"
                builder.appendLine(
                    "- ${slot.exerciseName}$note: ${slot.sets}×${slot.reps}$rpe$weight"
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

                val currentWeekKey = LocalDate.now().let {
                    it.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                            it.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                }

                // ONE definition of a rest day, used for both the per-week lines and the
                // average. The average previously used `7 - daysTrained` while the per-week
                // lines used `daysPassed - daysTrained`, so an in-progress week was counted two
                // different ways in the same section.
                fun restDaysIn(weekKey: Int, days: List<LocalDate>): Int {
                    val daysTrained = days.map { it.dayOfWeek }.toSet().size
                    val daysElapsed =
                        if (weekKey == currentWeekKey) LocalDate.now().dayOfWeek.value else 7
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
                    builder.appendLine("- W$week $year: $sessions sessions ($dayNames) – $restDays rest days$suffix")
                }
                if (sortedWeeks.size > maxDetailWeeks) {
                    val avgSessions = totalSessions.toFloat() / sortedWeeks.size
                    val avgRestDays = totalRestDays.toFloat() / sortedWeeks.size
                    builder.appendLine("- Average over ${sortedWeeks.size} weeks: %.1f sessions/week – %.1f rest days/week".format(java.util.Locale.US, avgSessions, avgRestDays))
                }

            } else {
                builder.appendLine("- Insufficient training data for frequency analysis.")
            }
            builder.appendLine()
        }
        val prompt = builder.toString()
        return prompt to (prompt.length / 4.0).roundToInt()


    }

    // Hjælper til dag‑forkortelser
    private fun dayOfWeekAbbreviation(day: java.time.DayOfWeek): String = when (day) {
        java.time.DayOfWeek.MONDAY -> "Mon"
        java.time.DayOfWeek.TUESDAY -> "Tue"
        java.time.DayOfWeek.WEDNESDAY -> "Wed"
        java.time.DayOfWeek.THURSDAY -> "Thu"
        java.time.DayOfWeek.FRIDAY -> "Fri"
        java.time.DayOfWeek.SATURDAY -> "Sat"
        java.time.DayOfWeek.SUNDAY -> "Sun"
    }


    // ─── HJÆLPEFUNKTIONER (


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

        // Drop exercises that have not been trained lately. This section answers "where am I
        // heading", and a machine last touched two months ago has no current direction — its last
        // verdict would sit beside live lifts as if it were one of them.
        //
        // Nothing is hidden by this: every session is still listed in TRAINING LOG with its date,
        // so a movement that was abandoned remains visible as an absence there.
        //
        // Measured from the newest session in the export rather than today, so re-reading an old
        // export does not silently empty the section. A window shorter than the cut-off excludes
        // nothing, which is correct — in a two-week export everything is recent.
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
                // Half against half, so every session counts — the same estimator the Analytics
                // screen uses, applied to the export's own window.
                //
                // It was `min(3, size/2)`: first three against last three, discarding everything
                // between. That was already an improvement on first-vs-last, but on a twelve-week
                // export with twenty sessions it still threw away fourteen of them, and the two
                // surfaces then disagreed about the same lift in the same days — the screen said
                // "trend flat, -2.0kg" while the prompt said "PLATEAU, -2.6kg". Same arithmetic
                // now; the numbers can still differ, but only because the WINDOWS differ, which
                // both surfaces state.
                //
                // The window stays the export's own. The prompt promises "everything below covers
                // this range unless a section says otherwise", and reaching into the period before
                // it — which is what the screen compares against — would break that quietly.
                val edge = (daily.size / 2).coerceAtLeast(1)
                val firstWindow = daily.take(edge)
                val lastWindow = daily.takeLast(edge)
                val firstVal = firstWindow.map { it.value }.average()
                val lastVal = lastWindow.map { it.value }.average()
                val diff = lastVal - firstVal
                val pct = if (firstVal > 0) (diff / firstVal) * 100.0 else 0.0

                // ✅ FIX D: Tjek om RPE-kilden er konsistent mellem første og sidste datapunkt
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

                // Below four sessions the window collapses to one session per side — exactly the
                // first-vs-last comparison the averaging was introduced to replace, because
                // `daily.size / 2` floors to 1 at three sessions. It shipped that way: Deadlift
                // and 45° Leg Press each had three sessions and were both called REGRESS, while
                // the bar weight had gone UP and only the reps had come down, which is what an
                // Intensification block is for. No verdict is better than a wrong one.
                if (edge < MIN_ENDPOINT_SESSIONS) {
                    builder.appendLine(
                        "- $name: ${firstVal.fmt()} → ${lastVal.fmt()}kg " +
                                "(${daily.size} sessions — too few to call a trend; " +
                                "needs ${MIN_ENDPOINT_SESSIONS * 2}+)" +
                                consistencyFlag
                    )
                    return@forEach
                }

                // Relative, not absolute. A flat ±2.5kg band called a 1.7% move on a 150kg
                // bench "progress" and a 6% move on a 40kg raise the same thing.
                val arrow = when {
                    pct >= NOISE_BAND_PERCENT -> "↑ PROG"
                    pct <= -NOISE_BAND_PERCENT -> "↓ REGRESS"
                    else -> "→ PLATEAU (within ±$NOISE_BAND_PERCENT% noise)"
                }

                builder.appendLine(
                    "- $name: ${firstVal.fmt()} → ${lastVal.fmt()}kg " +
                            "$arrow (${diff.fmt()}kg, ${pct.fmt()}%) " +
                            "[mean of first $edge vs last $edge of ${daily.size} sessions]" +
                            consistencyFlag
                )
            } else if (daily.size == 1) {
                builder.appendLine("- $name: ${daily.first().value.fmt()}kg (single data point, no trend yet)")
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
                        ex.exercise.exerciseId == exerciseId &&
                                ex.sets.any { it.isCompleted && it.rpe != null }
                    }
        }
    }

    private fun appendDataQualitySection(
        builder: StringBuilder,
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        dateRange: Pair<LocalDate, LocalDate>?,
        volume: Map<Int, WeeklyVolumeData>,
    ) {
        val completedManualSets = workouts
            .flatMap { it.exercises.flatMap { ex -> ex.sets } }
            .filter { it.isCompleted && !it.isAutoGenerated }

        val totalSets = completedManualSets.size
        val setsWithRpe = completedManualSets.count { it.rpe != null }
        val rpePercent = if (totalSets > 0) (setsWithRpe * 100) / totalSets else 0

        builder.appendLine("### DATA QUALITY")
        builder.appendLine("- Manual sets logged: $totalSets")
        builder.appendLine("- Sets with RPE: $setsWithRpe/$totalSets ($rpePercent%)")

        if (rpePercent < 70 && totalSets > 5) {
            builder.appendLine("⚠ WARNING: Low RPE coverage. e1RM estimates are unreliable for sets without RPE.")
        }

        // Counted in the same unit the volume rows above use. Reporting "weeks with sessions"
        // under a table of rotations left two different periods called the same thing again.
        val rotationDays = volume.values.firstOrNull { it.label != null }?.windowDays
        if (rotationDays != null) {
            val spanned = dateRange?.let { (from, to) ->
                (ChronoUnit.DAYS.between(from, to) / rotationDays + 1).toInt()
            }
            val denominator = spanned?.let { "/$it" } ?: ""
            builder.appendLine(
                "- Rotations with logged sessions: ${volume.size}$denominator ($rotationDays-day rotations)"
            )
            builder.appendLine()
            return
        }

        dateRange?.let { (rangeStart, rangeEnd) ->
            val totalWeeks = run {
                val startWeek = rangeStart.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                        rangeStart.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                val endWeek = rangeEnd.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                        rangeEnd.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                (endWeek - startWeek).coerceAtLeast(1) + 1
            }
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


    private fun calculateGlobalMax(workouts: List<WorkoutWithExercisesAndSetsManual>) = workouts
        .flatMap { it.exercises }
        .groupBy { it.exercise.exerciseId } // ✅ Global nøgle
        .mapValues { (_, exercises) ->
            exercises.flatMap { it.sets }
                .filter { it.isCompleted && !it.isAutoGenerated }
                .maxOfOrNull { it.weight } ?: 0.0
        }

    private fun buildTrendFromWorkouts(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        ids: Set<Long>
    ): MutableMap<Long, MutableList<Pair<LocalDate, Double>>> {
        val acc = mutableMapOf<Long, MutableList<Pair<LocalDate, Double>>>()
        if (ids.isEmpty()) return acc // Strenge filtrering: tom mængde returnerer tom kilde

        workouts.forEach { w ->
            w.exercises.forEach { ex ->
                if (ex.exercise.exerciseId !in ids) return@forEach
                val maxE1rm = ex.sets
                    // Same rep ceiling the extended (DB-side) trend applies, so the two sources
                    // of this exact number cannot disagree about which sets count.
                    .filter {
                        it.isCompleted && !it.isAutoGenerated &&
                                it.reps in 1..OneRMCalculator.E1RM_RELIABLE_REP_CEILING
                    }
                    .maxOfOrNull { set ->
                        OneRMCalculator.estimate1RM(
                            set.weight,
                            set.reps,
                            set.rpe
                        ) // ✅ Bevarer float-præcision (Bug 1)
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
