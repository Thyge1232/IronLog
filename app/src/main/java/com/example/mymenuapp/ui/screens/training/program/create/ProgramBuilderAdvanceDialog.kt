package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.runtime.Composable
import com.composables.icons.lucide.CalendarArrowUp
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization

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
private fun advanceBody(current: ProgramPeriodization): String {
    val next = current.nextBlockType.weekConfig(current.nextWeekInBlock)
    val backoffs = if (next.backoffSets == 0) {
        "no back-offs"
    } else {
        "${next.backoffSets} × ${formatPercent(next.backoffPercent * 100)} back-offs"
    }
    val nextWeek = if (current.isLastWeekInBlock) {
        "${current.nextBlockType.displayName} week ${current.nextWeekInBlock}"
    } else {
        "week ${current.nextWeekInBlock}"
    }
    val verb = when {
        next.volumeMultiplier > current.weekConfig.volumeMultiplier -> "rise"
        next.volumeMultiplier < current.weekConfig.volumeMultiplier -> "drop"
        else -> "stay"
    }
    return "${current.blockType.displayName} week ${current.weekInBlock} → $nextWeek. Only exercises on the " +
        "block scheme change. Targets $verb ×${formatMultiplier(current.weekConfig.volumeMultiplier)} → " +
        "×${formatMultiplier(next.volumeMultiplier)}. Planned exercises stay the same; " +
        "block-scheme top-set RPE ${formatRpe(current.weekConfig.baseRpe)} → " +
        "${formatRpe(next.baseRpe)}, $backoffs. HIT, straight sets, manual, custom and double " +
        "progression keep their own scheme."
}
