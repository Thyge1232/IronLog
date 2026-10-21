package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.TextBlue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.heading
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.TouchRole
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, Float?, Double?) -> Unit,
    programName: String? = null,
    incompleteSets: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    // #1: Ubesvaret skala persisteres som null for at beskytte data-integritet.
    var sleep by rememberSaveable { mutableStateOf<Int?>(null) }
    var stress by rememberSaveable { mutableStateOf<Int?>(null) }
    var rpe by rememberSaveable { mutableStateOf<Float?>(null) }
    // AC6: kept as the raw string so a half-typed "8" never becomes a bodyweight of 8 kg. It is
    // parsed once, on submit, and anything unparseable submits as null — the same "no reading"
    // the three scales above use for an untouched row.
    var bodyweight by rememberSaveable { mutableStateOf("") }
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    if (showCancelDialog) {
        IronLogConfirmDialog(
            title = "Discard survey?",
            body = "Workout will remain active.",
            confirmLabel = "Discard",
            onConfirm = { showCancelDialog = false; onDismiss() },
            onDismiss = { showCancelDialog = false },
            dismissLabel = "Keep Editing"
        )
    }
    // P13: Veto placeres i confirmValueChange så scrim-tap fanges før lukning.
    val surveySheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden) {
                showCancelDialog = true
                false
            } else true
        }
    )
    ModalBottomSheet(
        onDismissRequest = { showCancelDialog = true },
        sheetState = surveySheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())   // #2-guard: anchors add height; keep SAVE/CANCEL reachable
                // PSM-N1: Bundfrigang over navigation bar for scrollende indhold.
                .navigationBarsPadding()
                .padding(horizontal = SheetPadding, vertical = SheetPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Session Metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!programName.isNullOrBlank()) {   // F5 + #5 (K13): a program NAME is prose -> Inter titleSmall, not mono labelMedium (matches the already-fixed Notes subtitle rule)
                Text(
                    text = programName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text(
                text = "Optional recovery and exertion metrics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            // PSM-05: Advarsel ved uloggede sæt bruger SignalRole.WARNING med ikon.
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
                            // 6.46:1 light, 8.44:1 dark on this tint — the same pairing the
                            // critical scale cell uses, measured in the same round.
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
                options = SESSION_RPE_WHOLE,            // #1-bredde: primary row, 5 cells (~62dp @360dp)
                interleavedOptions = SESSION_RPE_HALF,  // half-steps inset under the primary gaps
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
                    // Digits and one separator. Filtering on input rather than validating on
                    // submit means the field cannot hold something it will silently discard.
                    val cleaned = input.replace(',', '.').filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) bodyweight = cleaned
                },
                label = { Text("Bodyweight (kg)") },
                placeholder = { Text("Optional") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(40.dp))
            IronLogPrimaryButton(
                text = "Save & Finish",
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onSubmit(sleep, stress, rpe, bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 })
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            IronLogTertiaryButton(
                onClick = { showCancelDialog = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}


@Composable
fun <T> SegmentedGridRow(
    label: String,
    options: List<T>,
    selectedValue: T?,          // #1: nullable -> null renders as "no button selected"
    // PSM-02: Gentaget tryk fravælger skalaen (returnerer null).
    onValueChange: (T?) -> Unit,
    display: (T) -> String,
    criticalCondition: (T) -> Boolean = { false },
    startLabel: String? = null,
    endLabel: String? = null,
    // Valgfri indskudt sekundærrække centreret mellem primære felter.
    interleavedOptions: List<T>? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            // PSM-03: one group for the whole scale. It spans BOTH bands on purpose — the
            // half-steps are more values on the same scale, not a second control, and a
            // screen reader has no other way to learn that 8 and 8.5 exclude each other.
            .selectableGroup()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            // PSM-08: TextBlue, not primary. The report screen replaced exactly this colour
            // twice (H2-#4, then P15) because primary measures 4.73:1 in dark; the sheet kept
            // the one both rounds rejected. TextBlue measures 9.65:1 dark, 8.72:1 light.
            color = TextBlue,
            modifier = Modifier
                .padding(bottom = 8.dp, start = 4.dp)
                // PSM-03: a heading, so TalkBack can jump between the three scales instead of
                // swiping through fourteen cells to reach the next one.
                .semantics { heading() }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SecondaryActionHeight)
                // PSM-04: ControlBorder sikrer mindst 3:1 kontrast på feltgrænser.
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
        // #1-bredde: inset secondary row. Outer Row carries the half-cell leading/
        // trailing offset via weight(0.5f) spacers; the inner bordered band takes
        // weight(size) so its cells match the primary row's cell width exactly.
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

// PSM-N2: the two bands used to carry a copy of this each, under a comment asking whoever came
// next to keep them in sync. Four of this round's fixes land inside it — four chances to change
// one copy and forget the other.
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
    // Read outside drawBehind: ControlBorder is a @Composable getter and the draw lambda is not
    // a composable scope.
    val dividerColor = ControlBorder
    val bgColor = when {
        isSelected && isCritical -> signalPalette(SignalRole.WARNING).tint
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected && isCritical -> signalPalette(SignalRole.WARNING).onTint
        // PSM-01: SelectionBlueOnTint, not primary — 4.24:1 light and 3.13:1 dark on this fill,
        // against 6.46:1 and 8.44:1 for the amber cell beside it. The app rendered the flagged
        // answer clearly and the ordinary one poorly. See the token's note in Theme.kt.
        isSelected -> SelectionBlueOnTint
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(bgColor)
            // PSM-03: selectable, not clickable. clickable announces "double tap to activate"
            // and says nothing about what is chosen; this carries the radio role and the
            // selected state into the accessibility tree.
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

