package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.OneRMCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class AiReportEngine @Inject constructor() {

    data class ActiveProgramContext(
        val name: String,
        val blockType: BlockType,
        val week: Int,
        val scheme: String,
        val splitDescription: String? = null,   // ny
        val programId: Long? = null,
        val extendedFrequencyWeeks: Map<Int, List<LocalDate>>? = null
    )

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private fun Double.fmt() = String.format(java.util.Locale.US, "%.1f", this)
    private fun Float.fmt() = String.format(java.util.Locale.US, "%.1f", this)

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: ActiveProgramContext?,
        weeklyVolume: Map<Int, WeeklyVolumeData>,
        muscleTargets: Map<com.example.mymenuapp.data.models.MuscleGroup, Int> = emptyMap(), // ✅ NY
        extendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    ): Pair<String, Int> {
        val builder = StringBuilder()


        // PROGRAM CONTEXT (udvidet med split)
        if (activeProgram != null && MetricType.Program_CTX in config.includedMetrics) {
            builder.appendLine("### ACTIVE PROGRAM")
            builder.appendLine("- Program: ${activeProgram.name}")
            builder.appendLine("- Block: ${activeProgram.blockType.displayName} (Week ${activeProgram.week})")
            builder.appendLine("- Scheme: ${activeProgram.scheme}")

            // INTENDED SPLIT
            if (!activeProgram.splitDescription.isNullOrBlank()) {
                builder.appendLine("- Split: ${activeProgram.splitDescription}")
            }
            builder.appendLine()
        }
           //EXECUTIVE SUMMARY
        // Efter: samme sted — K31 lukket (float ≠ "hard sets") + compliance % per muskel
        if (weeklyVolume.isNotEmpty() && MetricType.Volume in config.includedMetrics) {
            builder.appendLine("### EXECUTIVE SUMMARY (Weekly Volume vs Targets)")
            builder.appendLine("> Volume units = hard sets weighted by muscle role (Primary 1.0, Secondary 0.5). Targets are raw weekly hard-set goals.")
            if (muscleTargets.isNotEmpty()) {
                val targetStr = muscleTargets.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .joinToString(", ") { "${it.key}: ${it.value} sets" }
                builder.appendLine("> Weekly Targets: $targetStr")
            }
            weeklyVolume.toSortedMap().forEach { (key, data) ->
                val year = key / 100
                val week = key % 100
                val rpeInfo = data.avgRpe?.let { " (Avg RPE: ${it.fmt()})" } ?: ""
                val stats = data.muscleVolumes.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .joinToString(", ") { (muscle, vol) ->
                        val target = muscleTargets[muscle]
                        val targetPart = target?.let { " / target $it" } ?: ""
                        val compliancePart = if (target != null && target > 0) {
                            " (${((vol / target) * 100).roundToInt()}%)"
                        } else ""
                        "$muscle: ${vol.fmt()} vol$targetPart$compliancePart"
                    }
                if (stats.isNotEmpty()) builder.appendLine("- W$week $year: $stats$rpeInfo")
            }
            builder.appendLine()
        }
        // 3.5 DATA QUALITY
        appendDataQualitySection(builder, workouts, config.dateRange)

        val globalMaxMap = calculateGlobalMax(workouts)
        if (config.granularity != Granularity.Insight) {
            builder.appendLine("### TRAINING LOG")
            workouts.forEach { w ->
                val hasCompletedWork = w.exercises.any { it.sets.any { s -> s.isCompleted } }
                if (!hasCompletedWork) return@forEach

                builder.appendLine("## ${w.workout.scheduledDate.format(dateFormatter)}")

                // Conditional Recovery Info
                if (MetricType.Recovery in config.includedMetrics) {
                    val parts = listOfNotNull(
                        w.workout.sleepQuality?.let { "Sleep: $it/5" },
                        w.workout.lifeStress?.let { "Stress: $it/5" },
                        w.workout.sessionFatigueRating?.let { "Session RPE: $it/10" }
                    )
                    if (parts.isNotEmpty()) {
                        builder.appendLine(" > Recovery: ${parts.joinToString(", ")}")
                    } else {
                        builder.appendLine(" > Recovery: NOT LOGGED (apply caution to volume/intensity recommendations)")
                    }
                }

                w.exercises.forEach { ex ->
                    val exMax = globalMaxMap[ex.exercise.exerciseId] ?: 0.0
                    val validSets = ex.sets.filter {
                        it.isCompleted && (it.weight >= (exMax * 0.4) || it.weight == 0.0 || exMax < 15.0)
                    }

                    if (validSets.isNotEmpty()) {
                        builder.append("- ${ex.exerciseName}: ")
                        val setStrings = if (config.granularity == Granularity.Raw) {
                            validSets.map { set ->
                                val e1rm = OneRMCalculator.estimate1RM(set.weight, set.reps, set.rpe)
                                val e1rmStr = when {
                                    set.rpe != null -> " (e1RM: ${e1rm.fmt()})"
                                    set.reps in 5..12 -> " (e1RM: ${e1rm.fmt()} est. RPE9)"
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
                                    reps in 5..12 -> " (e1RM: ${e1rm.fmt()} est. RPE9)"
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
                    if (MetricType.Notes in config.includedMetrics) {
                        // Exercise-level note (independent of logged sets)
                        ex.exercise.notes?.takeIf { it.isNotBlank() }?.let { note ->
                            builder.appendLine("  Note [${ex.exerciseName}]: \"$note\"")
                        }
                        // Set-level notes on ALL completed sets (not just validSets)
                        val noteSets = ex.sets.filter { it.isCompleted && !it.note.isNullOrBlank() }
                        if (noteSets.isNotEmpty()) {
                            val noteParts = noteSets.map { s -> "set ${s.setNumber}: \"${s.note.orEmpty()}\"" }
                            builder.appendLine("  Set notes [${ex.exerciseName}]: ${noteParts.joinToString("; ")}")
                        }
                    }

                    // ── Safety-critical: PAIN (always emitted, NOT gated) ────────
                    // Checked on ALL completed sets (not just validSets) so a
                    // light/technique set below the 40% weight guard still surfaces.
                    val completedSets = ex.sets.filter { it.isCompleted }
                    val painSets = completedSets.filter { (it.painLevel ?: 0) > 0 }
                    if (painSets.isNotEmpty()) {
                        val painParts = painSets.map { s ->
                            val loc = s.painLocation?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                            "set ${s.setNumber}: ${s.painLevel}/10$loc"
                        }
                        builder.appendLine("  ⚠ PAIN [${ex.exerciseName}]: ${painParts.joinToString("; ")}")
                    }
                } // ← w.exercises.forEach lukkes HER (ex stadig i scope ovenfor)
                builder.appendLine()
            }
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

            val freqWeeks = activeProgram.extendedFrequencyWeeks
            if (freqWeeks != null && freqWeeks.isNotEmpty()) {
                val sortedWeeks = freqWeeks.toSortedMap()
                val maxDetailWeeks = 8
                var weeksIncluded = 0
                var totalSessions = 0
                var totalRestDays = 0

                sortedWeeks.forEach { (key, days) ->
                    val year = key / 100
                    val week = key % 100
                    val sessions = days.size
                    val daysTrained = days.map { it.dayOfWeek }.sorted().toSet()
                    val restDays = 7 - daysTrained.size

                    totalSessions += sessions
                    totalRestDays += restDays

                    if (weeksIncluded < maxDetailWeeks) {
                        // ✅ FIX: Eksplicit markering af missede uger (0 sessions)
                        val dayNames = if (daysTrained.isEmpty()) "MISSED WEEK" else daysTrained.joinToString(", ") { dayOfWeekAbbreviation(it) }
                        builder.appendLine("- W$week $year: $sessions sessions ($dayNames) – $restDays rest days")
                        weeksIncluded++
                    }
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
        java.time.DayOfWeek.MONDAY    -> "Mon"
        java.time.DayOfWeek.TUESDAY   -> "Tue"
        java.time.DayOfWeek.WEDNESDAY -> "Wed"
        java.time.DayOfWeek.THURSDAY  -> "Thu"
        java.time.DayOfWeek.FRIDAY    -> "Fri"
        java.time.DayOfWeek.SATURDAY  -> "Sat"
        java.time.DayOfWeek.SUNDAY    -> "Sun"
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
            buildTrendFromWorkouts(workouts, ids).mapValuesTo(mutableMapOf()) { (_, v) -> v.toList() }

        if (!extendedData.isNullOrEmpty()) {
            extendedData.filterKeys { it in ids }.forEach { (id, points) ->
                fallbackData[id] = points
            }
        }

        if (fallbackData.isEmpty()) return

        builder.appendLine("### STRENGTH TRENDS (Max e1RM)")
        fallbackData.forEach { (exId, points) ->
            val name = nameLookup[exId] ?: "Exercise $exId"

            // Aggregér pr. dag
            val daily = points.groupBy { it.first }
                .mapValues { (_, list) -> list.maxOf { it.second } }
                .entries.sortedBy { it.key }

            if (daily.size >= 2) {
                val firstEntry = daily.first()
                val lastEntry = daily.last()
                val firstVal = firstEntry.value
                val lastVal = lastEntry.value
                val diff = lastVal - firstVal
                val pct = if (firstVal > 0) (diff / firstVal) * 100.0 else 0.0

                // ✅ FIX D: Tjek om RPE-kilden er konsistent mellem første og sidste datapunkt
                val isFirstLogged = isRpeLoggedForExerciseOnDate(workouts, exId, firstEntry.key)
                val isLastLogged = isRpeLoggedForExerciseOnDate(workouts, exId, lastEntry.key)

                val consistencyFlag = if (isFirstLogged != isLastLogged) {
                    " [MIXED RPE SOURCES: Compare with caution]"
                } else {
                    ""
                }

                val arrow = when {
                    diff >= 2.5 -> "↑ PROG"
                    diff <= -2.5 -> "↓ REGRESS"
                    else -> "→ PLATEAU (noise ±2.5kg)"
                }

                builder.appendLine(
                    "- $name: ${firstVal.fmt()} → ${lastVal.fmt()}kg " +
                            "$arrow (${diff.fmt()}kg, ${pct.fmt()}%)$consistencyFlag"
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
        dateRange: Pair<LocalDate, LocalDate>?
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
            builder.appendLine("⚠ WARNING: Low RPE compliance. e1RM estimates are unreliable for sets without RPE.")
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
                    .filter { it.isCompleted && !it.isAutoGenerated } // ✅ Fjerner arbitrært RPE >= 9f filter (Bug 3)
                    .maxOfOrNull { set ->
                        OneRMCalculator.estimate1RM(set.weight, set.reps, set.rpe) // ✅ Bevarer float-præcision (Bug 1)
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
