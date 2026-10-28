package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import com.example.mymenuapp.domain.ai.WeeklyVolumeData
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
import java.time.LocalDate

sealed class ExportEvent {
    data class SharePrompt(val prompt: String) : ExportEvent()
    data class CopyAndOpenChatGpt(val prompt: String) : ExportEvent()
    data class CopyAndOpenGemini(val prompt: String) : ExportEvent()
    data class ShowInfo(val message: String) : ExportEvent()
    data class ShowUndo(val message: String, val exerciseId: Long) : ExportEvent() // A#2: Tilføjet for undo Snackbar

    // A2: samme mekanik for en handling der rammer hele mængden. Den kunne ikke
    // udtrykkes med ShowUndo, som kun bærer ét id — og det er netop derfor
    // "Clear All" endte uden fortrydelse, mens enkelt-fjern havde den.
    data class ShowUndoAll(val message: String, val exerciseIds: Set<Long>) : ExportEvent()
    data class ShowImportUndo(val message: String) : ExportEvent()
}

data class AiExportUiState(
    val today: LocalDate,
    val lastExportDestination: String? = null,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val muscleTargets: Map<MuscleGroup, Int> = emptyMap(),
    val baselineTargets: Map<MuscleGroup, Int> = emptyMap(),
    val weeklyVolumeSummary: Map<Int, WeeklyVolumeData> = emptyMap(),
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val config: ExportConfig = ExportConfig(),
    val workouts: List<WorkoutWithExercisesAndSetsManual> = emptyList(),
    val generatedPrompt: String = "",
    val tokenCount: Int = 0,
    val showPrivacyDialog: Boolean = false,
    val hasAcceptedPrivacy: Boolean = false,
    val errorMessage: String? = null,
    val activeProgramContext: AiReportEngine.ActiveProgramContext? = null,
    val isExercisePickerVisible: Boolean = false,
    val exerciseSearchQuery: String = "",
    val orphanExerciseNames: Map<Long, String> = emptyMap(),
    val importedRawText: String = "",
    val parsedPatch: ValidatedAiPatch? = null,
    val selectedActionIds: Set<String> = emptySet(),
    val isAnalyzing: Boolean = false,
    val isImporting: Boolean = false
)

internal data class AiImportUndo(
    val plannedExercises: Map<Long, PlannedExercise>,
    val slots: Map<Long, ExerciseSlot>,
    val nextTargets: Map<Long, PlannedExercise> = emptyMap()
)

internal fun buildSplitDescription(days: List<WorkoutDayTemplate>): String {
    if (days.isEmpty()) return "Program has no workout days defined"
    val sorted = days.sortedBy { it.orderIndex }
    return sorted.joinToString(", ") { day ->
        val label = if (day.isRestDay) "Rest" else day.name
        "Day ${day.orderIndex + 1}: $label"
    }
}

internal fun buildCsvLine(
    row: WorkoutExerciseSetJoin,
    nameMap: Map<Long, String>,
    adherenceByWorkout: Map<Long, Int?>
): String {
    val exerciseName = nameMap[row.baseExerciseId] ?: "Ex${row.baseExerciseId}"
    return buildString {
        append("${row.scheduledDate},")
        append(escapeCsv(exerciseName)); append(',')
        append("${row.setNumber ?: ""},")
        append("${row.weight ?: ""},")
        append("${row.reps ?: ""},")
        append("${row.rpe ?: ""},")
        append("${row.estimated1RM ?: ""},")
        append("${row.volume ?: ""},")
        append("${row.sleepQuality ?: ""},")
        append("${row.lifeStress ?: ""},")
        append("${row.sessionFatigueRating ?: ""},")
        append("${adherenceByWorkout[row.workoutId] ?: ""},")
        append("${row.durationMinutes ?: ""},")
        append(escapeCsv(row.blockType)); append(',')
        append("${row.weekInBlock ?: ""}")
        append('\n')
    }
}

internal fun escapeCsv(value: String?): String {
    if (value.isNullOrEmpty()) return ""
    return if (value.contains(",") || value.contains("\n") || value.contains("\"")) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
    }
}
