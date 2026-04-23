package com.example.mymenuapp.ui.screens.training.analytics

import com.example.mymenuapp.domain.AnalyticsCalculator
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class AiReportEngine @Inject constructor() {

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig
    ): Pair<String, Int> {
        val builder = StringBuilder()

        // System instruction
        builder.appendLine("### SYSTEM INSTRUCTIONS")
        builder.appendLine("You are a world-class strength and hypertrophy coach. Analyze the athlete's data and provide actionable, evidence-based recommendations.")
        builder.appendLine("Focus: ${config.focus.name}. ${config.focus.description}")
        builder.appendLine()

        // Period context
        val (start, end) = config.dateRange
            ?: (workouts.firstOrNull()?.workout?.scheduledDate to workouts.lastOrNull()?.workout?.scheduledDate)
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
                val exerciseName = "Exercise ${e.exercise.exerciseId}"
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
            val completedSets = ex.sets.filter { it.isCompleted }
            if (completedSets.isEmpty()) return@forEach

            val topSet = if (config.granularity == Granularity.SUMMARY) {
                listOfNotNull(completedSets.maxByOrNull { it.volume })
            } else {
                completedSets
            }

            topSet.forEach { set ->
                val fatigueStatus =
                    AnalyticsCalculator.checkFatigue(set.estimated1RM, 0.0) // placeholder
                val fatigueTag = when (fatigueStatus) {
                    AnalyticsCalculator.FatigueStatus.WARNING -> "[FATIGUE: WARNING]"
                    AnalyticsCalculator.FatigueStatus.CRITICAL -> "[FATIGUE: CRITICAL]"
                    else -> ""
                }
                builder.append(
                    "- ${set.weight}kg × ${set.reps} @${set.rpe ?: "-"} (e1RM: ${
                        "%.1f".format(
                            set.estimated1RM
                        )
                    }) $fatigueTag"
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

    fun generateCsv(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig
    ): String {
        val sb = StringBuilder()
        sb.appendLine("date;exercise;setNumber;weight;reps;rpe;estimated1RM;volume;sleep;stress;sessionRPE;painLevel;painLocation;note")
        workouts.forEach { w ->
            val date = w.workout.scheduledDate.toString()
            w.exercises.forEach { ex ->
                ex.sets.filter { it.isCompleted }.forEach { set ->
                    sb.append("$date;")
                    sb.append("Ex${ex.exercise.exerciseId};")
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
                    sb.append("${set.painLocation ?: ""};")
                    sb.append(set.note?.replace(";", ",") ?: "")
                    sb.appendLine()
                }
            }
        }
        return sb.toString()
    }

    private fun estimateTokens(text: String): Int = (text.length / 4.0).roundToInt()
}