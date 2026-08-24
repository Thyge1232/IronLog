package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetFooterPadding
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.perform

/**
 * FUS-2 (fusionsplan §4): Rest days-arket — samme skelet som CustomProgressionBottomSheet
 * (header udenfor scroll, sticky footer) og med samme veto-mekanik (P14): M3 skjuler arket
 * FØR onDismissRequest kaldes, så discard-dialogen kun virker fra confirmValueChange.
 * Arket hostes i VolumeCockpitScreen; Apply lukker via kaldestedet (F2), ikke herinde.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RestDaysSheet(
    currentValue: Int,                    // -1 = auto, som ProgramTemplate
    trainingDaysPerRotation: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selected by remember { mutableIntStateOf(currentValue) }
    val initial = remember { currentValue }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val isDirtyNow by rememberUpdatedState(selected != initial)

    // FUS-2: vetoet bor i confirmValueChange, ikke onDismissRequest — M3 skjuler arket
    // FØR onDismissRequest kaldes (samme grund som P14 i CustomProgressionBottomSheet).
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,      // MS-01: APPLY må ikke være under fold
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && isDirtyNow) {
                showDiscardDialog = true
                false
            } else true
        }
    )
    val requestDismiss: () -> Unit = {
        if (selected != initial) showDiscardDialog = true else onDismiss()
    }

    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "Discard uncommitted rest days setting?",
            confirmLabel = "DISCARD",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "KEEP EDITING"
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // HEADER — udenfor scroll (samme mønster som CustomProgressionBottomSheet)
            Column(Modifier.fillMaxWidth().padding(horizontal = SheetPadding, vertical = 16.dp)) {
                Text(
                    "REST DAYS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Rest days per rotation",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            // INDHOLD
            Column(
                Modifier.fillMaxWidth()
                    .padding(horizontal = SheetPadding)
                    .padding(bottom = 16.dp)
            ) {
                // FUS-2: chip-vægtene er den MÅLTE fordeling fra RotationChips (#VC-10) —
                // uniform weight(1f) brød "Auto"-labelen ved 360dp/fontScale 1,3.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-1 to "Auto", 1 to "1", 2 to "2", 3 to "3").forEach { (v, label) ->
                        IronLogFilterChip(
                            selected = selected == v,
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                selected = v
                            },
                            label = { Text(label) },
                            minHeight = SecondaryActionHeight,
                            modifier = Modifier.weight(if (label.length > 1) 1.6f else 1f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (selected == -1) {
                    // FUS-2: Auto er ikke længere en sort boks — reglen og resultatet står der:
                    Text(
                        text = if (trainingDaysPerRotation in 1..7)
                            "Auto — follows your split → ${7 - trainingDaysPerRotation} rest days"
                        else "Auto — follows your split",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // STICKY FOOTER — samme struktur som CustomProgressionBottomSheet
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(SheetFooterPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronLogTertiaryButton(
                        // Samme guard som scrim — de to veje ud er enige (MS-03).
                        text = "Cancel",
                        onClick = requestDismiss,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    IronLogPrimaryButton(
                        text = "Apply",
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            onApply(selected)
                        },
                        modifier = Modifier.weight(1f),
                        height = SecondaryActionHeight,
                        shape = MaterialTheme.shapes.large
                    )
                }
            }
        }
    }
}
