package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import com.example.mymenuapp.domain.ai.WeeklyVolumeData
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
import java.time.LocalDate
import kotlinx.serialization.Serializable

sealed class ExportEvent {
    data class CopyAndOpenChatGpt(val prompt: String) : ExportEvent()
    data class CopyAndOpenGemini(val prompt: String) : ExportEvent()
    data class SharePrompt(val prompt: String) : ExportEvent()
    data class ShowInfo(val message: String) : ExportEvent()
    data class ShowUndo(val message: String, val exerciseId: Long) : ExportEvent()

    // ShowUndo carries one id; clearing the whole selection needs its own event.
    data class ShowUndoAll(val message: String, val exerciseIds: Set<Long>) : ExportEvent()
}

enum class AiExportPendingAction {
    PROMPT,
    CSV
}

data class AiExportUiState(
    val today: LocalDate,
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
    val pendingAction: AiExportPendingAction? = null,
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
    val isImporting: Boolean = false,
    /** Confirmation for the last applied AI import while its undo is still stored; null otherwise. */
    val importConfirmation: String? = null,
    val hasPendingImportDraft: Boolean = false
)

@Serializable
internal data class AiImportUndo(
    val plannedExercises: Map<Long, PlannedExercise>,
    val slots: Map<Long, ExerciseSlot>,
    val nextTargets: Map<Long, PlannedExercise> = emptyMap(),
    val touchedSets: Map<Long, List<SetInput>> = emptyMap(),
    val swaps: Map<Long, AiSwapUndo> = emptyMap(),
    val appliedCount: Int = 0,
    /** Wall-clock time of the apply; 0 for a snapshot that never recorded it, which is treated as expired. */
    val appliedAtMs: Long = 0L
)

/** A swap rebuilds both the row and its sets, so undo needs the pair, not just the targets. */
@Serializable
internal data class AiSwapUndo(
    val row: PlannedExercise,
    val sets: List<SetInput>
)

internal fun buildSplitDescription(days: List<WorkoutDayTemplate>): String {
    if (days.isEmpty()) return "Program has no workout days defined"
    val sorted = days.sortedBy { it.orderIndex }
    return sorted.joinToString(", ") { day ->
        val label = if (day.isRestDay) "Rest" else day.name
        "Day ${day.orderIndex + 1}: $label"
    }
}

/** `null` when the LEFT JOIN found no planned exercise or set, so the row has nothing to write. */
internal fun buildCsvLine(
    row: WorkoutExerciseSetJoin,
    nameMap: Map<Long, String>,
    adherenceByWorkout: Map<Long, Int?>
): String? {
    val exerciseId = row.exerciseId ?: return null
    if (row.setId == null) return null
    val baseId = row.baseExerciseId ?: exerciseId
    val exerciseName = nameMap[baseId] ?: "Ex$baseId"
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
    // A leading formula character makes a spreadsheet evaluate the cell; an apostrophe keeps it text.
    val guarded = if (value.first() in FORMULA_PREFIXES) "'$value" else value
    val normalized = guarded.replace("\r\n", "\n").replace('\r', '\n')
    return if (normalized.contains(",") || normalized.contains("\n") || normalized.contains("\"")) {
        "\"${normalized.replace("\"", "\"\"")}\""
    } else {
        normalized
    }
}

private const val FORMULA_PREFIXES = "=+-@"
