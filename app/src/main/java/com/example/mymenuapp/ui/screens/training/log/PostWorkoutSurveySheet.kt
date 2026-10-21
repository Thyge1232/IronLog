package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.ClipboardX
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette

private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)
private val SESSION_RPE_HALF = listOf(6.5f, 7.5f, 8.5f, 9.5f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, Float?, Double?) -> Unit,
    programName: String? = null,
    incompleteSets: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    // Ubesvaret skala persisteres som null; halvskrevet bodyweight bliver aldrig et tal.
    var sleep by rememberSaveable { mutableStateOf<Int?>(null) }
    var stress by rememberSaveable { mutableStateOf<Int?>(null) }
    var rpe by rememberSaveable { mutableStateOf<Float?>(null) }
    var bodyweight by rememberSaveable { mutableStateOf("") }
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    if (showCancelDialog) {
        IronLogConfirmDialog(
            title = "Discard survey?",
            body = "Workout will remain active.",
            confirmLabel = "Discard",
            onConfirm = { showCancelDialog = false; onDismiss() },
            onDismiss = { showCancelDialog = false },
            dismissLabel = "Keep editing",
            icon = Lucide.ClipboardX
        )
    }
    // Veto i confirmValueChange fanger scrim-tap, før skuffen lukker.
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
                icon = Lucide.Activity,
                closeContentDescription = "Close session metrics"
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Session metrics")
                    if (!programName.isNullOrBlank()) {
                        Text(
                            text = programName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Save & finish",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onSubmit(sleep, stress, rpe, bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 })
                },
                secondaryText = "Cancel",
                onSecondaryClick = { showCancelDialog = true }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Optional recovery and exertion metrics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (incompleteSets > 0) {
                Surface(
                    color = signalPalette(SignalRole.WARNING).tint,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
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
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = SignalAmberOnTint
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            SegmentedGridRow(
                label = "Sleep quality",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = sleep,
                onValueChange = {
                    sleep = it; haptic.perform(TouchRole.TICK)
                },
                display = { it.toString() },
                criticalCondition = { it <= 2 },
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
                criticalCondition = { it >= 4 },
                startLabel = "Low",
                endLabel = "High"
            )
            SegmentedGridRow(
                label = "Session RPE",
                options = SESSION_RPE_WHOLE,
                interleavedOptions = SESSION_RPE_HALF,
                selectedValue = rpe,
                onValueChange = {
                    rpe = it; haptic.perform(TouchRole.TICK)
                },
                display = { formatRpe(it) },
                criticalCondition = { it >= 9f },
                startLabel = "Light",
                endLabel = "Maximal"
            )
            Spacer(Modifier.height(20.dp))
            IronLogTextField(
                value = bodyweight,
                onValueChange = { input: String ->
                    val cleaned = input.replace(',', '.').filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) bodyweight = cleaned
                },
                label = { Text("Bodyweight (kg)") },
                placeholder = { Text("Optional") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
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
    criticalCondition: (T) -> Boolean = { false },
    startLabel: String? = null,
    endLabel: String? = null,
    interleavedOptions: List<T>? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .selectableGroup()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextBlue,
            modifier = Modifier
                .padding(bottom = 8.dp, start = 4.dp)
                .semantics { heading() }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SecondaryActionHeight)
                .border(1.dp, ControlBorder, IronLogCompactShape)
                .clip(IronLogCompactShape)
        ) {
            options.forEachIndexed { index, option ->
                SegmentedGridCell(
                    text = display(option),
                    isSelected = selectedValue == option,
                    isCritical = criticalCondition(option),
                    drawTrailingDivider = index < options.size - 1,
                    onClick = { onValueChange(if (selectedValue == option) null else option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (!interleavedOptions.isNullOrEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(0.5f))
                Row(
                    modifier = Modifier
                        .weight(interleavedOptions.size.toFloat())
                        .height(SecondaryActionHeight)
                        .border(1.dp, ControlBorder, IronLogCompactShape)
                        .clip(IronLogCompactShape)
                ) {
                    interleavedOptions.forEachIndexed { index, option ->
                        SegmentedGridCell(
                            text = display(option),
                            isSelected = selectedValue == option,
                            isCritical = criticalCondition(option),
                            drawTrailingDivider = index < interleavedOptions.size - 1,
                            onClick = { onValueChange(if (selectedValue == option) null else option) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.weight(0.5f))
            }
        }
        if (startLabel != null || endLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = startLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = endLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SegmentedGridCell(
    text: String,
    isSelected: Boolean,
    isCritical: Boolean,
    drawTrailingDivider: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val dividerColor = ControlBorder
    val bgColor = when {
        isSelected && isCritical -> signalPalette(SignalRole.WARNING).tint
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected && isCritical -> signalPalette(SignalRole.WARNING).onTint
        // SelectionBlueOnTint, ikke primary: 4,24:1 lyst / 3,13:1 mørkt på denne flade.
        isSelected -> SelectionBlueOnTint
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(bgColor)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = {
                    haptic.perform(if (isSelected) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                    onClick()
                }
            )
            .drawBehind {
                if (drawTrailingDivider) {
                    drawLine(
                        color = dividerColor,
                        start = Offset(size.width, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}
