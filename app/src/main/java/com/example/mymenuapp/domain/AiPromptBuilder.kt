package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.screens.training.analytics.AiWorkoutSession
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class AiCoachingFocus {
    HYPERTROPHY,
    STRENGTH,
    PLATEAU_BREAKER
}




/**
 * Aggregeret summary for hele eksportperioden.
 * Sendes til AiPromptBuilder sammen med sessionList.
 */
data class AiExportSummary(
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val totalWorkouts: Int,
    val workoutsPerWeek: Double,
    val totalTonnageKg: Double,
    val avgTonnagePerSession: Double,
    val muscleGroupSummaries: List<AiMuscleGroupSummary>,
    val bestE1RMPerExercise: List<Pair<String, Double>>, // (øvelsenavn, e1RM kg)
    val avgIntensityPercent: Double                      // % af e1RM brugt i gennemsnit
)

data class AiMuscleGroupSummary(
    val muscleGroup: MuscleGroup,
    val totalSets: Int,
    val setsPerWeek: Double
)

data class AiExerciseDetail(
    val exerciseName: String,
    val sets: List<SetInput>,
    val fatigueStatus: AnalyticsCalculator.FatigueStatus? = null,
    val fatigueDropPercent: Double? = null
)

object AiPromptBuilder {

    fun buildPrompt(
        focus: AiCoachingFocus,
        recentSessions: List<AiWorkoutSession>
    ): String {
        val builder = StringBuilder()

        // 1. System instruktioner
        builder.appendLine("### SYSTEM INSTRUCTIONS")
        builder.appendLine("Du er en verdensklasse, evidensbaseret styrkeløft- og hypertrofi-coach. Du analyserer atletens rådata og giver konkrete, handlingsorienterede råd.")

        val focusText = when (focus) {
            AiCoachingFocus.HYPERTROPHY -> "Mål: Hypertrofi og muskelvækst. Fokusér på volumen, RIR og træthedsstyring."
            AiCoachingFocus.STRENGTH -> "Mål: Maksimal styrke (1RM). Fokusér på specificitet, intensitet og CNS recovery."
            AiCoachingFocus.PLATEAU_BREAKER -> "Mål: Plateau-bryder. Analyser data for stagnation. Er atleten overreached (dårlig søvn/stress + stagnerende løft) eller under-trænet?"
        }
        builder.appendLine("Atletens Nuværende Fokus: $focusText\n")

        // 2. Program kontekst (hvis tilgængelig)
        val firstSession = recentSessions.firstOrNull()
        if (firstSession?.programName != null) {
            builder.appendLine("### AKTIVT PROGRAM")
            builder.appendLine("- Navn: ${firstSession.programName}")

            // Hent periodiseringsdata fra det første sessions program (antager at alle sessions hører til samme aktive program)
            val program = recentSessions.firstOrNull()?.program
            if (program != null) {
                val blockType = program.blockType ?: "Intensification"
                val mesoName = program.mesoName ?: program.name
                val week = program.currentWeek
                val progression = program.progressionScheme ?: "RPE-based"

                builder.appendLine("### PERIODISERING")
                builder.appendLine("- Bloktype: $blockType")
                builder.appendLine("- Mesocyklus: $mesoName")
                builder.appendLine("- Uge: $week")
                builder.appendLine("- Progressionsmodel: $progression")

                // Tilføj target RPE baseret på blockType (brug BlockType enum hvis tilgængelig)
                val targetRpe = when (blockType.lowercase()) {
                    "intensification" -> "9-10"
                    "peak" -> "9-10"
                    "deload" -> "6-7"
                    else -> "8-9"
                }
                builder.appendLine("- Mål-RPE: $targetRpe")
                builder.appendLine()
            }
            if (firstSession.weekNumber != null) {
                builder.appendLine("- Uge: ${firstSession.weekNumber}")
            }
            // Periodiseringsmetadata (fra ProgramTemplate)
            firstSession.program?.let { program ->
                if (program.blockType != null) {
                    builder.appendLine("- Bloktype: ${program.blockType}")
                }
                if (program.mesoName != null) {
                    builder.appendLine("- Mesocyklus: ${program.mesoName}")
                }
                if (program.progressionScheme != null) {
                    builder.appendLine("- Progressionsmodel: ${program.progressionScheme}")
                }
            }
            builder.appendLine()
        }

        // 3. Træningshistorik (ALTID med, uanset program)
        builder.appendLine("### TRÆNINGSHISTORIK (Seneste sessioner)")

        if (recentSessions.isEmpty()) {
            builder.appendLine("Ingen træningsdata endnu.")
            return builder.toString()
        }

        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        recentSessions.forEach { session ->
            val header = when {
                session.programName != null && session.dayName != null && session.weekNumber != null ->
                    "#### Uge ${session.weekNumber}, ${session.dayName} (${session.workout.scheduledDate.format(formatter)})"
                else ->
                    "#### Dato: ${session.workout.scheduledDate.format(formatter)}"
            }
            builder.appendLine(header)

            // Recovery kontekst
            val sleep = session.workout.sleepQuality?.let { "$it/10" } ?: "Ukendt"
            val stress = session.workout.lifeStress?.let { "$it/10" } ?: "Ukendt"
            val rpe = session.workout.sessionFatigueRating?.let { "$it/10" } ?: "Ukendt"
            builder.appendLine("> **Recovery Kontekst** -> Søvn: $sleep | Livsstress: $stress | Samlet Trænings-RPE: $rpe")

            session.exercises.forEach { exerciseDetail ->
                val fatigueSuffix = when (exerciseDetail.fatigueStatus) {
                    AnalyticsCalculator.FatigueStatus.WARNING -> " ⚠️ FATIGUE WARNING (${String.format("%.1f", exerciseDetail.fatigueDropPercent)}% drop)"
                    AnalyticsCalculator.FatigueStatus.CRITICAL -> " 🔴 CRITICAL FATIGUE (${String.format("%.1f", exerciseDetail.fatigueDropPercent)}% drop)"
                    else -> ""
                }
                builder.append("- **${exerciseDetail.exerciseName}**$fatigueSuffix\n")

                exerciseDetail.sets.forEach { set ->
                    val rpeText = set.rpe?.let { "RPE: $it" } ?: ""
                    val est1RmText = set.estimated1RM?.let { "Est. 1RM: ${String.format("%.1f", it)}kg" } ?: ""
                    builder.append("  - Sæt ${set.setNumber}: ${set.weight}kg x ${set.reps} reps [$rpeText | $est1RmText]\n")
                }
            }
            builder.appendLine()
        }

        // 4. Afsluttende opgave
        builder.appendLine("### OPGAVE TIL DIG")
        builder.appendLine("1. Analyser udviklingen i 1RM og volumen på tværs af dagene.")
        builder.appendLine("2. Vurder atletens recovery (søvn/stress) og om det påvirker præstationen.")
        builder.appendLine("3. Giv 3 konkrete anbefalinger til næste træningsuge baseret på atletens fokus.")

        return builder.toString()
    }
}