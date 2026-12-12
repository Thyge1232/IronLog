package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeightInput
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorMeta
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.groupedHorizontalItemShape
import com.example.mymenuapp.ui.theme.perform
import kotlin.math.roundToInt

private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)

/** Svarene i spørgeskemaet; ens med udgangspunktet betyder, at intet er ændret. */
data class SurveyAnswers(
    val sleep: Int? = null,
    val stress: Int? = null,
    val rpe: Float? = null,
    val bodyweight: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    /** Melder svarene videre; resultatet kommer tilbage via [saveState], ejet af ViewModel'en. */
    onSubmit: (Int?, Int?, Float?, Double?) -> Unit,
    initial: SurveyAnswers = SurveyAnswers(),
    saveState: SurveySaveState = SurveySaveState.IDLE,
    lastBodyweightKg: Double? = null
) {
    val haptic = LocalHapticFeedback.current
    var sleep by rememberSaveable { mutableStateOf(initial.sleep) }
    var stress by rememberSaveable { mutableStateOf(initial.stress) }
    var rpe by rememberSaveable { mutableStateOf(initial.rpe) }
    var bodyweight by rememberSaveable { mutableStateOf(initial.bodyweight) }
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    val isSaving = saveState == SurveySaveState.SAVING
    val saveFailed = saveState == SurveySaveState.FAILED
    val hasAnySelection = sleep != null || stress != null || rpe != null || bodyweight.isNotBlank()
    val isDirty = SurveyAnswers(sleep, stress, rpe, bodyweight) != initial
    // IL-132: ingen vej lukker arket, før lagringen har svaret; bagefter kræver ændrede svar bekræftelse.
    val requestClose = {
        if (!isSaving) {
            if (isDirty) showCancelDialog = true else onDismiss()
        }
    }
    val isSavingNow by rememberUpdatedState(isSaving)
    val isDirtyNow by rememberUpdatedState(isDirty)
    if (showCancelDialog) {
        IronLogConfirmDialog(
            title = "Discard metrics?",
            body = "Workout is already saved.",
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
                when {
                    isSavingNow -> false
                    isDirtyNow -> {
                        showCancelDialog = true
                        false
                    }
                    else -> true
                }
            } else true
        }
    )
    IronLogBottomSheet(
        onDismissRequest = requestClose,
        sheetState = surveySheetState,
        header = {
            IronLogSheetHeader(
                onClose = requestClose,
                closeContentDescription = "Close session metrics"
            ) {
                Text("Session metrics")
            }
        },
        footer = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (saveFailed) {
                    Text(
                        text = "Couldn't save. Your answers are kept — try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                IronLogPrimaryButton(
                    text = "Save",
                    enabled = !isSaving && (hasAnySelection || isDirty),
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onSubmit(
                            sleep,
                            stress,
                            rpe,
                            bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = PrimaryActionHeight,
                    shape = PillShape
                )
            }
        }
    ) {
        val focusManager = LocalFocusManager.current
        val windowInfo = LocalWindowInfo.current
        var clearedInitialFocus by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            focusManager.clearFocus(force = true)
        }
        LaunchedEffect(windowInfo.isWindowFocused) {
            if (windowInfo.isWindowFocused && !clearedInitialFocus) {
                clearedInitialFocus = true
                focusManager.clearFocus(force = true)
            }
        }
        SurveyFields(
            sleep = sleep,
            onSleep = { sleep = it },
            stress = stress,
            onStress = { stress = it },
            rpe = rpe,
            onRpe = { rpe = it },
            bodyweight = bodyweight,
            onBodyweight = { bodyweight = it },
            lastBodyweightKg = lastBodyweightKg,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp)
        )
    }
}

/** De fire valgfrie målingsfelter, som arket samler ind. */
@Composable
internal fun SurveyFields(
    sleep: Int?,
    onSleep: (Int?) -> Unit,
    stress: Int?,
    onStress: (Int?) -> Unit,
    rpe: Float?,
    onRpe: (Float?) -> Unit,
    bodyweight: String,
    onBodyweight: (String) -> Unit,
    modifier: Modifier = Modifier,
    lastBodyweightKg: Double? = null
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SegmentedGridRow(
            label = "Sleep quality",
            options = listOf(1, 2, 3, 4, 5),
            selectedValue = sleep,
            onValueChange = onSleep,
            display = { it.toString() },
            startLabel = "Poor",
            endLabel = "Good"
        )
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = CardHairline)
        SegmentedGridRow(
            label = "Life stress",
            options = listOf(1, 2, 3, 4, 5),
            selectedValue = stress,
            onValueChange = onStress,
            display = { it.toString() },
            startLabel = "Low stress",
            endLabel = "High stress"
        )
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = CardHairline)
        SegmentedGridRow(
            label = "Effort (RPE 6–10)",
            options = SESSION_RPE_WHOLE,
            selectedValue = rpe,
            onValueChange = onRpe,
            display = { if (it <= 6f) "≤6" else formatRpe(it) },
            startLabel = "Light",
            endLabel = "Maximal"
        )
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = CardHairline)
        val suggestedBw = lastBodyweightKg?.takeIf { it > 0.0 }?.let(::formatWeightInput)
        val currentBw = bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 }
        val stepBase = currentBw ?: lastBodyweightKg?.takeIf { it > 0.0 }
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
                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) onBodyweight(cleaned)
                },
                placeholder = {
                    Text(
                        text = suggestedBw ?: "—",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = PlaceholderAlpha),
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
        if (suggestedBw != null || stepBase != null) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (suggestedBw != null) {
                    val isChipSelected = bodyweight == suggestedBw
                    IronLogFilterChip(
                        selected = isChipSelected,
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onBodyweight(if (isChipSelected) "" else suggestedBw)
                        },
                        label = { Text("$suggestedBw kg") }
                    )
                }
                if (stepBase != null) {
                    IronLogFilterChip(
                        selected = false,
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            val next = ((stepBase - 0.1) * 10.0).roundToInt() / 10.0
                            if (next >= 20.0) onBodyweight(formatWeightInput(next))
                        },
                        label = { Text("−0.1") }
                    )
                    IronLogFilterChip(
                        selected = false,
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            val next = ((stepBase + 0.1) * 10.0).roundToInt() / 10.0
                            if (next <= 300.0) onBodyweight(formatWeightInput(next))
                        },
                        label = { Text("+0.1") }
                    )
                }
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
                val poleSuffix = when {
                    index == 0 && startLabel != null -> " — $startLabel"
                    index == options.lastIndex && endLabel != null -> " — $endLabel"
                    else -> ""
                }
                SegmentedGridCell(
                    text = display(option),
                    label = label,
                    poleSuffix = poleSuffix,
                    isSelected = selectedValue == option,
                    shape = groupedHorizontalItemShape(index, options.size),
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
    label: String,
    poleSuffix: String = "",
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val bgColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val textColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(SecondaryActionHeight)
            .clip(shape)
            .background(bgColor)
            .border(segmentCellBorder(isSelected), shape)
            // A11Y-009: the scale name rides on the cell. It goes in contentDescription, not
            // stateDescription: TalkBack reads stateDescription *instead of* the state, which
            // would swallow the "selected" the radio already reports.
            .semantics { contentDescription = "$label, $text$poleSuffix" }
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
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
                color = textColor,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = IronLogAutoSizeFloorMeta,
                    maxFontSize = MaterialTheme.typography.bodyLarge.fontSize
                )
            )
        }
    }
}
