package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ClipboardX
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette

private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, Float?, Double?) -> Unit,
    incompleteSets: Int = 0,
    /** Post-session entry: the workout is already saved, so closing only drops these answers. */
    workoutAlreadySaved: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    var sleep by rememberSaveable { mutableStateOf<Int?>(null) }
    var stress by rememberSaveable { mutableStateOf<Int?>(null) }
    var rpe by rememberSaveable { mutableStateOf<Float?>(null) }
    var bodyweight by rememberSaveable { mutableStateOf("") }
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    if (showCancelDialog) {
        IronLogConfirmDialog(
            title = if (workoutAlreadySaved) "Discard metrics?" else "Discard survey?",
            body = if (workoutAlreadySaved) {
                "Workout is already saved."
            } else {
                "Workout will remain active."
            },
            confirmLabel = "Discard",
            onConfirm = { showCancelDialog = false; onDismiss() },
            onDismiss = { showCancelDialog = false },
            dismissLabel = "Keep editing",
            icon = Lucide.ClipboardX
        )
    }
    val surveySheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden) {
                showCancelDialog = true
                false
            } else true
        }
    )
    IronLogBottomSheet(
        onDismissRequest = { showCancelDialog = true },
        sheetState = surveySheetState,
        header = {
            IronLogSheetHeader(
                onClose = { showCancelDialog = true },
                closeContentDescription = "Close session metrics",
                subtitle = "Optional recovery and exertion metrics."
            ) {
                Text("Session metrics")
            }
        },
        footer = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Spacer(Modifier.height(12.dp))
                IronLogPrimaryButton(
                    text = "Save",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onSubmit(sleep, stress, rpe, bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 })
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = PrimaryActionHeight,
                    shape = PillShape
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (incompleteSets > 0) {
                Surface(
                    color = signalPalette(SignalRole.WARNING).tint,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = SignalAmberOnTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (incompleteSets == 1) "1 incomplete set"
                                else "$incompleteSets incomplete sets",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight(650),
                                color = SignalAmberOnTint
                            )
                        }
                        Text(
                            text = "Incomplete sets stay in the log but count as neither hard sets nor volume.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalAmberOnTint,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
            SegmentedGridRow(
                label = "Sleep quality",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = sleep,
                onValueChange = {
                    sleep = it; haptic.perform(TouchRole.TICK)
                },
                display = { it.toString() },
                startLabel = "Poor",
                endLabel = "Good"
            )
            SegmentedGridRow(
                label = "Life stress",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = stress,
                onValueChange = {
                    stress = it; haptic.perform(TouchRole.TICK)
                },
                display = { it.toString() },
                startLabel = "Low",
                endLabel = "High"
            )
            SegmentedGridRow(
                label = "Effort (RPE 6–10)",
                options = SESSION_RPE_WHOLE,
                selectedValue = rpe,
                onValueChange = {
                    rpe = it; haptic.perform(TouchRole.TICK)
                },
                display = { formatRpe(it) },
                selectedNote = { if (it == 10f) "Max effort" else null },
                startLabel = "Light",
                endLabel = "Maximal"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Bodyweight (kg)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IronLogTextField(
                    value = bodyweight,
                    onValueChange = { input: String ->
                        val cleaned = input.replace(',', '.').filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) bodyweight = cleaned
                    },
                    placeholder = {
                        Text(
                            "—",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight(650),
                                textAlign = TextAlign.Center
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight(650),
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.width(136.dp)
                )
            }
        }
    }
}

@Composable
fun <T> SegmentedGridRow(
    label: String,
    options: List<T>,
    selectedValue: T?,
    onValueChange: (T?) -> Unit,
    display: (T) -> String,
    selectedNote: (T) -> String? = { null },
    startLabel: String? = null,
    endLabel: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .selectableGroup()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, option ->
                SegmentedGridCell(
                    text = display(option),
                    isSelected = selectedValue == option,
                    shape = when {
                        index == 0 -> RoundedCornerShape(
                            topStart = 24.dp,
                            bottomStart = 24.dp,
                            topEnd = 6.dp,
                            bottomEnd = 6.dp
                        )
                        index == options.lastIndex -> RoundedCornerShape(
                            topStart = 6.dp,
                            bottomStart = 6.dp,
                            topEnd = 24.dp,
                            bottomEnd = 24.dp
                        )
                        else -> RoundedCornerShape(6.dp)
                    },
                    onClick = { onValueChange(if (selectedValue == option) null else option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (startLabel != null || endLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = startLabel.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = endLabel.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val note = selectedValue?.let(selectedNote)
        if (options.any { selectedNote(it) != null }) {
            // Fast notehøjde: noten må ikke skubbe felterne under rækken (B5-07).
            val noteLineHeight = MaterialTheme.typography.labelMedium.lineHeight
            val noteMinHeight = with(LocalDensity.current) { noteLineHeight.toDp() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(min = noteMinHeight),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { option ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    ) {
                        if (option == selectedValue && note != null) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Valgt flise: `SelectedOutline` oven på `secondaryContainer` (B5-06, #70). */
@Composable
internal fun segmentCellBorder(isSelected: Boolean): BorderStroke =
    if (isSelected) BorderStroke(1.dp, SelectedOutline)
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

@Composable
private fun SegmentedGridCell(
    text: String,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val bgColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val textColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(SecondaryActionHeight)
            .clip(shape)
            .background(bgColor)
            .border(segmentCellBorder(isSelected), shape)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = {
                    haptic.perform(if (isSelected) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isSelected) FontWeight(650) else FontWeight(500)
                ),
                color = textColor
            )
        }
    }
}
