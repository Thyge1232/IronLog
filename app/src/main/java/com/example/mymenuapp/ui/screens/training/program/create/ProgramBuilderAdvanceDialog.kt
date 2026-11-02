package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.runtime.Composable
import com.composables.icons.lucide.CalendarArrowUp
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun AdvancePeriodizationDialog(
    current: ProgramPeriodization,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onEdit: (() -> Unit)? = null
) {
    val dismissLabel = when {
        onEdit == null -> "Cancel"
        current.isLastWeekInBlock -> "Change block…"
        else -> "Change week…"
    }
    IronLogConfirmDialog(
        title = "${advanceLabel(current)}?",
        body = advanceBody(current),
        confirmLabel = advanceConfirmLabel(current),
        onConfirm = onConfirm,
        onDismiss = onEdit ?: onDismiss,
        onDismissRequest = onDismiss,
        dismissLabel = dismissLabel,
        destructive = false,
        icon = Lucide.CalendarArrowUp
    )
}

internal fun advanceLabel(current: ProgramPeriodization): String =
    if (current.isLastWeekInBlock) {
        "Advance to ${current.nextBlockType.displayName} week 1"
    } else {
        "Advance to week ${current.nextWeekInBlock}"
    }

private fun advanceConfirmLabel(current: ProgramPeriodization): String =
    if (current.isLastWeekInBlock) {
        "Start ${current.nextBlockType.displayName}"
    } else {
        "Advance"
    }

// Samme tekst for uge- og blokskifte; kun øvelser på blok-strategien ændres (docs/redesign/owner_decisions.md #36).
// UX-015: tre linjer om blok-strategien, målet og de øvrige øvelser.
private fun advanceBody(current: ProgramPeriodization): String {
    val next = current.nextBlockType.weekConfig(current.nextWeekInBlock)
    val backoffs = if (next.backoffSets == 0) {
        "no back-offs"
    } else {
        "${next.backoffSets} back-offs at ${formatPercent(next.backoffPercent * 100)}"
    }
    return "Block sync lifts: top set RPE ${formatRpe(current.weekConfig.baseRpe)} → " +
        "${formatRpe(next.baseRpe)}, $backoffs.\n" +
        "Weekly set targets per muscle: " +
        "${targetShiftLabel(next.volumeMultiplier / current.weekConfig.volumeMultiplier)}.\n" +
        "Other exercises keep their own plan."
}

/** Målets ændring i procent; multiplikatoren selv er intern aritmetik (UX-015). */
internal fun targetShiftLabel(ratio: Float): String {
    val percent = ((ratio - 1f) * 100f).roundToInt()
    return when {
        percent > 0 -> "+$percent%"
        percent < 0 -> "−${abs(percent)}%"
        else -> "0%"
    }
}
