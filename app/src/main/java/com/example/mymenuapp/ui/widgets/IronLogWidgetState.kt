package com.example.mymenuapp.ui.widgets

import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatSignedKg
import java.time.LocalDate

/** Pure display state for the Next Workout home-screen widget. */
data class NextWorkoutWidgetState(
    val hasProgram: Boolean,
    val programName: String,
    val dayTitle: String,
    val completedSets: Int,
    val totalSets: Int,
    val nextWorkoutSummary: String,
)

/** Pure display state for the Bodyweight Trend home-screen widget. */
data class BodyweightTrendWidgetState(
    val latestKg: Double?,
    val delta7dKg: Double?,
    val trendLabel: String,
)

internal fun buildNextWorkoutWidgetState(
    program: ProgramTemplate?,
    dayName: String?,
    workout: PlannedWorkout?,
    sets: List<SetInput>,
): NextWorkoutWidgetState {
    if (program == null && workout == null) {
        return NextWorkoutWidgetState(
            hasProgram = false,
            programName = "IronLog",
            dayTitle = "No active program",
            completedSets = 0,
            totalSets = 0,
            nextWorkoutSummary = "Create a program to start",
        )
    }
    val resolvedProgramName = program?.name?.trim()?.takeIf { it.isNotEmpty() } ?: "IronLog"
    val resolvedDayTitle = workout?.dayType?.trim()?.takeIf { it.isNotEmpty() }
        ?: dayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: "Today"
    val totalSets = sets.size
    val completedSets = sets.count { it.isCompleted }
    val summary = formatNextWorkoutSummary(
        completedSets = completedSets,
        totalSets = totalSets,
        isWorkoutCompleted = workout?.isCompleted == true,
    )
    return NextWorkoutWidgetState(
        hasProgram = true,
        programName = resolvedProgramName,
        dayTitle = resolvedDayTitle,
        completedSets = completedSets,
        totalSets = totalSets,
        nextWorkoutSummary = summary,
    )
}

internal fun formatNextWorkoutSummary(
    completedSets: Int,
    totalSets: Int,
    isWorkoutCompleted: Boolean = false,
): String = when {
    totalSets <= 0 -> "Ready to start"
    isWorkoutCompleted || completedSets >= totalSets -> "Completed · $completedSets/$totalSets sets"
    else -> "$completedSets/$totalSets sets"
}

internal fun nextWorkoutProgressPercent(state: NextWorkoutWidgetState): Int {
    if (state.totalSets <= 0) return 0
    return (state.completedSets.coerceIn(0, state.totalSets) * 100) / state.totalSets
}

internal fun buildBodyweightTrendWidgetState(
    readings: List<BodyweightReading>,
    today: LocalDate,
): BodyweightTrendWidgetState {
    val daily = readings
        .asSequence()
        .filter { !it.date.isAfter(today) && it.kg.isFinite() && it.kg > 0f }
        .groupBy { it.date }
        .entries
        .sortedBy { it.key }
        .map { (date, entries) ->
            date to entries.map { it.kg.toDouble() }.average()
        }
    val latest = daily.lastOrNull()
        ?: return BodyweightTrendWidgetState(
            latestKg = null,
            delta7dKg = null,
            trendLabel = "Tap + to log",
        )
    val (latestDate, latestKg) = latest
    val cutoff = latestDate.minusDays(7)
    val baseline = daily.lastOrNull { !it.first.isAfter(cutoff) }
        ?: daily.firstOrNull { it.first.isBefore(latestDate) }
    val delta7dKg = baseline?.let { latestKg - it.second }
    val trendLabel = if (delta7dKg == null) {
        "Single weigh-in"
    } else {
        "7d: ${formatSignedKg(delta7dKg)}"
    }
    return BodyweightTrendWidgetState(
        latestKg = latestKg,
        delta7dKg = delta7dKg,
        trendLabel = trendLabel,
    )
}

internal fun formatLatestBodyweight(latestKg: Double?): String =
    latestKg?.takeIf { it.isFinite() && it > 0.0 }
        ?.let { "${formatComputedKg(it)} kg" }
        ?: "—"
