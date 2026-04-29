package com.example.mymenuapp.ui.screens.analytics

// ✅ FJERNEDE: import androidx.compose.material3.DatePickerDefaults.dateFormatter
import com.example.mymenuapp.domain.OneRMCalculator
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class AiReportEngine @Inject constructor() {

    data class ActiveProgramContext(
        val name: String,
        val blockType: com.example.mymenuapp.domain.BlockType,
        val week: Int,
        val scheme: String
    )

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private fun Double.fmt() = String.format(java.util.Locale.US, "%.1f", this)
    private fun Float.fmt() = String.format(java.util.Locale.US, "%.1f", this)

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: ActiveProgramContext?,
        weeklyVolume: Map<Int, WeeklyVolumeData>
    ): Pair<String, Int> {
        val builder = StringBuilder()

        // 1. SYSTEM INSTRUCTIONS
        builder.appendLine("### SYSTEM INSTRUCTIONS\nYou are a world-class strength coach. Analyze provided data strictly. Treat (est. RPE9) as historical approximations.\n")

        // 2. PROGRAM CONTEXT
        if (activeProgram != null && MetricType.PROGRAM_CTX in config.includedMetrics) {
            builder.appendLine("### ACTIVE PROGRAM")
            builder.appendLine("- Program: ${activeProgram.name}")
            builder.appendLine("- Block: ${activeProgram.blockType.displayName} (Week ${activeProgram.week})")
            builder.appendLine("- Scheme: ${activeProgram.scheme}\n")
        }

        // 3. EXECUTIVE SUMMARY
        if (weeklyVolume.isNotEmpty() && MetricType.VOLUME in config.includedMetrics) {
            builder.appendLine("### EXECUTIVE SUMMARY (Weekly Hard Sets)")
            builder.appendLine("> Weighted: Primary (1.0), Secondary (0.5)")
            weeklyVolume.toSortedMap().forEach { (week, data) ->
                val rpeInfo = data.avgRpe?.let { " (Avg RPE: ${it.fmt()} - logged only)" } ?: ""
                val stats = data.muscleVolumes.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .joinToString(", ") { "${it.key}: ${it.value.fmt()}" }
                if (stats.isNotEmpty()) builder.appendLine("- Week $week: $stats$rpeInfo")
            }
            builder.appendLine()
        }

        // 4. TRAINING LOG
        val globalMaxMap = calculateGlobalMax(workouts)
        builder.appendLine("### TRAINING LOG")
        workouts.forEach { w ->
            val hasCompletedWork = w.exercises.any { it.sets.any { s -> s.isCompleted } }
            if (!hasCompletedWork) return@forEach

            builder.appendLine("## ${w.workout.scheduledDate.format(dateFormatter)}")

            // Conditional Recovery Info
            if (MetricType.RECOVERY in config.includedMetrics) {
                val parts = listOfNotNull(
                    w.workout.sleepQuality?.let { "Sleep: $it/10" },
                    w.workout.lifeStress?.let { "Stress: $it/10" },
                    w.workout.sessionFatigueRating?.let { "Session RPE: $it/10" }
                )
                if (parts.isNotEmpty()) builder.appendLine("> ${parts.joinToString(", ")}")
            }

            w.exercises.forEach { ex ->
                val exMax = globalMaxMap[ex.exercise.exerciseId] ?: 0.0
                // Sanity Filter: 40% threshold, beskytter 0kg og små vægte (<15kg)
                val validSets = ex.sets.filter {
                    it.isCompleted && (it.weight >= (exMax * 0.4) || it.weight == 0.0 || exMax < 15.0)
                }

                if (validSets.isNotEmpty()) {
                    builder.append("- ${ex.exerciseName}: ")
                    val grouped = validSets.groupBy { Triple(it.weight, it.reps, it.rpe) }
                    val setStrings = grouped.map { (key, list) ->
                        val (weight, reps, rpe) = key
                        val rir = if (rpe != null) (10f - rpe).toInt().coerceAtLeast(0) else 1
                        val e1rm = com.example.mymenuapp.domain.OneRMCalculator.estimate1RM(weight, reps + rir)

                        // Low-rep Guard for historisk data
                        val e1rmStr = when {
                            rpe != null -> " (e1RM: ${e1rm.fmt()})"
                            reps >= 5 -> " (e1RM: ${e1rm.fmt()} est. RPE9)"
                            else -> ""
                        }
                        val prefix = if (list.size > 1) "${list.size}x " else ""
                        "$prefix${weight.fmt()}kg x $reps @${rpe?.fmt() ?: "-"}$e1rmStr"
                    }
                    builder.append(setStrings.joinToString(", "))
                    builder.appendLine()
                }
            }
            builder.appendLine()
        }

        // 5. STRENGTH TRENDS
        if (MetricType.STRENGTH_TREND in config.includedMetrics) {
            appendStrengthTrendSection(builder, workouts, config.strengthTrendExerciseIds)
        }

        builder.appendLine("### TASK\n${config.focus.specificQuestion}")
        val prompt = builder.toString()
        return prompt to (prompt.length / 3.0).toInt()
    }

    // ─── HJÆLPEFUNKTIONER (

    private fun appendWorkoutSection(
        builder: StringBuilder,
        workout: WorkoutWithExercisesAndSetsManual,
        config: ExportConfig,
        globalMaxMap: Map<Long, Double>
    ) {
        val w = workout.workout
        builder.appendLine("## ${w.scheduledDate.format(dateFormatter)}")

        if (MetricType.RECOVERY in config.includedMetrics) {
            builder.appendLine("> Sleep: ${w.sleepQuality ?: "?"}/10, Stress: ${w.lifeStress ?: "?"}/10")
        }

        workout.exercises.forEach { ex ->
            val exMax = globalMaxMap[ex.exercise.exerciseId] ?: 0.0

            // SANITY FILTER: 20kg Absolute Floor + 40% Threshold
            val validSets = ex.sets.filter { set ->
                val isBodyweight = set.weight == 0.0
                val passesThreshold = set.weight >= (exMax * 0.4)
                val passesFloor = exMax >= 20.0
                set.isCompleted && (isBodyweight || (passesThreshold && passesFloor))
            }

            if (validSets.isNotEmpty()) {
                builder.append("- ${ex.exerciseName}: ")

                if (MetricType.VOLUME in config.includedMetrics) {
                    val grouped = validSets.groupBy { Triple(it.weight, it.reps, it.rpe) }
                    val setStrings = grouped.map { (key, list) ->
                        val (weight, reps, rpe) = key
                        val e1rm = if (rpe != null) {
                            val rir = (10f - rpe).toInt().coerceAtLeast(0)
                            OneRMCalculator.estimate1RM(weight, reps + rir)
                        } else {
                            OneRMCalculator.estimate1RM(weight, reps + 1)
                        }

                        val e1rmStr = if (rpe != null) "%.1f".format(e1rm) else "%.1f (est. RPE9)" .format(e1rm)
                        val prefix = if (list.size > 1) "${list.size}x " else ""
                        "$prefix${weight}kg x $reps @${rpe ?: "-"} (e1RM: $e1rmStr)"                    }
                    builder.append(setStrings.joinToString(", "))
                } else {
                    builder.append("${validSets.size} sets")
                }
                builder.appendLine()
            }
        }
        builder.appendLine()
    }

    private fun appendStrengthTrendSection(builder: StringBuilder, workouts: List<WorkoutWithExercisesAndSetsManual>, ids: Set<Long>) {
        val trendData = mutableMapOf<String, MutableList<Pair<java.time.LocalDate, Double>>>()
        workouts.forEach { w ->
            w.exercises.forEach { ex ->
                if (ids.isNotEmpty() && ex.exercise.exerciseId !in ids) return@forEach

                // Kun reelle arbejdssæt i trend-beregning
                val maxE1rm = ex.sets.filter { it.isCompleted && !it.isAutoGenerated }.maxOfOrNull { set ->
                    val rir = if (set.rpe != null) (10f - set.rpe).toInt().coerceAtLeast(0) else 1
                    com.example.mymenuapp.domain.OneRMCalculator.estimate1RM(set.weight, set.reps + rir)
                } ?: 0.0

                if (maxE1rm > 0) trendData.getOrPut(ex.exerciseName) { mutableListOf() }.add(w.workout.scheduledDate to maxE1rm)
            }
        }
        if (trendData.isNotEmpty()) {
            builder.appendLine("### STRENGTH TRENDS (Max e1RM)")
            trendData.filter { it.value.size >= 2 }.forEach { (name, points) ->
                val sorted = points.sortedBy { it.first }
                val diff = sorted.last().second - sorted.first().second
                val arrow = if (diff > 0.5) "↑" else if (diff < -0.5) "↓" else "→"
                builder.appendLine("- $name: ${sorted.first().second.fmt()} -> ${sorted.last().second.fmt()}kg $arrow (${diff.fmt()}kg)")
            }
            builder.appendLine()
        }
    }

    private fun appendInsightSection(builder: StringBuilder, workouts: List<WorkoutWithExercisesAndSetsManual>) {
        val totalVolume = workouts.sumOf { w -> w.exercises.sumOf { e -> e.sets.sumOf { it.volume } } }
        builder.appendLine("### AGGREGATED INSIGHTS")
        builder.appendLine("- Total Sessions: ${workouts.size}")
        builder.appendLine("- Total Volume: ${"%.0f".format(totalVolume)} kg\n")
    }

    private fun calculateGlobalMax(workouts: List<WorkoutWithExercisesAndSetsManual>) = workouts
        .flatMap { it.exercises }
        .groupBy { it.exercise.exerciseId } // ✅ Global nøgle
        .mapValues { (_, exercises) ->
            exercises.flatMap { it.sets }
                .filter { it.isCompleted && !it.isAutoGenerated }
                .maxOfOrNull { it.weight } ?: 0.0
        }

    private fun estimateTokens(text: String): Int {
        return (text.length / 3.0).roundToInt()
    }
}
