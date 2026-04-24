package com.example.mymenuapp.ui.screens.analytics

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class AiReportEngine @Inject constructor() {

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    data class ActiveProgramContext(
        val name: String,
        val blockType: com.example.mymenuapp.domain.BlockType,
        val week: Int,
        val scheme: String
    )

    fun generateCsv(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: ActiveProgramContext? = null
    ): String {
        val sb = StringBuilder()

        // Program‑kontekst som kommentar
        if (activeProgram != null && MetricType.PROGRAM_CTX in config.includedMetrics) {
            sb.appendLine("# Program: ${escapeCsv(activeProgram.name)} | Block: ${escapeCsv(activeProgram.blockType.displayName)} (Week ${activeProgram.week}) | Scheme: ${escapeCsv(activeProgram.scheme)}")
        }
        sb.appendLine("date;exercise;setNumber;weight;reps;rpe;estimated1RM;volume;sleep;stress;sessionRPE;painLevel;painLocation;note")

        workouts.forEach { w ->
            val date = w.workout.scheduledDate.toString()
            w.exercises.forEach { ex ->
                ex.sets.filter { it.isCompleted }.forEach { set ->
                    sb.append("$date;")
                    // Bevarer det oprindelige fallback for ukendte øvelser
                    sb.append("${escapeCsv(ex.exerciseName.ifEmpty { "Ex${ex.exercise.exerciseId}" })};")
                    sb.append("${set.setNumber};")
                    sb.append("${set.weight};")
                    sb.append("${set.reps};")
                    sb.append("${set.rpe ?: ""};")
                    sb.append("${set.estimated1RM};")
                    sb.append("${set.volume};")
                    sb.append("${w.workout.sleepQuality ?: ""};")
                    sb.append("${w.workout.lifeStress ?: ""};")
                    sb.append("${w.workout.sessionFatigueRating ?: ""};")
                    sb.append("${set.painLevel ?: ""};")
                    sb.append("${escapeCsv(set.painLocation)};")
                    sb.append(escapeCsv(set.note))
                    sb.appendLine()
                }
            }
        }
        return sb.toString()
    }


    private fun appendInsightSection(
        builder: StringBuilder,
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig
    ) {
        val totalVolume = workouts.sumOf { w ->
            w.exercises.sumOf { e -> e.sets.filter { it.isCompleted }.sumOf { it.volume } }
        }
        val totalSessions = workouts.size
        val avgVolumePerSession = if (totalSessions > 0) totalVolume / totalSessions else 0.0

        builder.appendLine("**Aggregated Metrics:**")
        builder.appendLine("- Total volume: ${"%.0f".format(totalVolume)} kg")
        builder.appendLine("- Avg volume/session: ${"%.0f".format(avgVolumePerSession)} kg")
        builder.appendLine("- Sessions: $totalSessions")

        // Top e1RM per exercise (brug exerciseId som placeholder – i praksis bør du slå navne op)
        val bestE1RM = mutableMapOf<String, Double>()
        workouts.forEach { w ->
            w.exercises.forEach { e ->
                val exerciseName = e.exerciseName.ifEmpty { "Exercise ${e.exercise.exerciseId}" }
                val maxE1RM =
                    e.sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0
                if (maxE1RM > (bestE1RM[exerciseName] ?: 0.0)) {
                    bestE1RM[exerciseName] = maxE1RM
                }
            }
        }
        if (bestE1RM.isNotEmpty()) {
            builder.appendLine("\n**Best e1RM this period:**")
            bestE1RM.entries.sortedByDescending { it.value }.take(5).forEach { (name, e1rm) ->
                builder.appendLine("- $name: ${"%.1f".format(e1rm)} kg")
            }
        }
        builder.appendLine()
    }

    private fun appendWorkoutSection(
        builder: StringBuilder,
        workout: WorkoutWithExercisesAndSetsManual,
        config: ExportConfig
    ) {
        val w = workout.workout
        builder.appendLine("### ${w.scheduledDate.format(dateFormatter)}")
        if (MetricType.RECOVERY in config.includedMetrics) {
            builder.appendLine("> Sleep: ${w.sleepQuality ?: "?"}/10, Stress: ${w.lifeStress ?: "?"}/10, Session RPE: ${w.sessionFatigueRating ?: "?"}/10")
        }

        workout.exercises.forEach { ex ->
            val exerciseName = ex.exerciseName.ifEmpty { "Exercise ${ex.exercise.exerciseId}" }
            val completedSets = ex.sets.filter { it.isCompleted }

            // 🆕 Vis øvelsen selvom den ikke blev udført (vigtig kontekst til AI)
            if (completedSets.isEmpty()) {
                builder.appendLine("- $exerciseName: [NO SETS COMPLETED]")
                return@forEach
            }

            val topSet = if (config.granularity == Granularity.SUMMARY) {
                listOfNotNull(completedSets.maxByOrNull { it.volume })
            } else {
                completedSets
            }

            topSet.forEach { set ->
                builder.append(
                    "- $exerciseName: ${set.weight}kg × ${set.reps} @${set.rpe ?: "-"} (e1RM: ${"%.1f".format(set.estimated1RM)})"
                )
                if (MetricType.PAIN_NOTES in config.includedMetrics) {
                    if (set.painLevel != null && set.painLevel > 0) {
                        builder.append(" [Pain: ${set.painLevel}/10 ${set.painLocation ?: ""}]")
                    }
                    if (!set.note.isNullOrBlank()) {
                        builder.append("\n  > Note: ${set.note}")
                    }
                }
                builder.appendLine()
            }
        }
        builder.appendLine()
    }

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: ActiveProgramContext? = null
    ): Pair<String, Int> {
        val builder = StringBuilder()

        // System instruction
        builder.appendLine("### SYSTEM INSTRUCTIONS")
        builder.appendLine("You are a world-class strength and hypertrophy coach. Analyze the athlete's data and provide actionable, evidence-based recommendations.")
        builder.appendLine("Focus: ${config.focus.name}. ${config.focus.description}")
        builder.appendLine()

        // Aktivt program – respekterer togglet
        if (activeProgram != null && MetricType.PROGRAM_CTX in config.includedMetrics) {
            builder.appendLine("### ACTIVE PROGRAM")
            builder.appendLine("- Program: ${activeProgram.name}")
            builder.appendLine("- Block: ${activeProgram.blockType.displayName} (Week ${activeProgram.week})")
            builder.appendLine("- Progression scheme: ${activeProgram.scheme}")
            builder.appendLine()
        }

        // Period context – sikker fallback, så vi aldrig viser "null"
        val start = config.dateRange?.first
            ?: workouts.firstOrNull()?.workout?.scheduledDate
            ?: LocalDate.now().minusWeeks(4)

        val end = config.dateRange?.second
            ?: workouts.lastOrNull()?.workout?.scheduledDate
            ?: LocalDate.now()

        builder.appendLine("### PERIOD: $start → $end (${workouts.size} sessions)")
        builder.appendLine()

        // Granularity
        if (config.granularity == Granularity.INSIGHT) {
            appendInsightSection(builder, workouts, config)
        } else {
            workouts.forEach { workout ->
                appendWorkoutSection(builder, workout, config)
            }
        }

        // Task
        builder.appendLine("### TASK")
        builder.appendLine(config.focus.specificQuestion)
        builder.appendLine("Provide 3 concrete, prioritized recommendations for the next training week.")

        val prompt = builder.toString()
        val tokens = estimateTokens(prompt)
        return prompt to tokens
    }

    private fun escapeCsv(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        return if (value.contains(";") || value.contains("\n") || value.contains("\"")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun estimateTokens(text: String): Int {
        // Konservativ: hver 3. karakter ≈ 1 token for træningsdata (tal, specialtegn).
        // Giver ca. 20% margin i forhold til cl100k_base for typiske IronLog-prompts.
        return (text.length / 3.0).roundToInt()
    }
}