package com.example.mymenuapp.ui.screens.analytics

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Scale
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatSignedDecimal
import com.example.mymenuapp.ui.theme.ControlOutline
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.GroupShape
import com.example.mymenuapp.ui.theme.IronLogTextFieldShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Startvægt, når hverken datoen eller historikken har en vejning; stepperne justerer derfra. */
private const val DEFAULT_BODYWEIGHT_KG = 80.0
private const val MIN_BODYWEIGHT_KG = 20.0
private const val MAX_BODYWEIGHT_KG = 300.0
private const val MAX_TREND_POINTS_IN_SHEET = 60
private const val MAX_RECENT_WEIGH_INS = 10
private val BODYWEIGHT_INPUT_REGEX = Regex("""\d{0,3}(\.\d{0,2})?""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBodyweightSheet(
    date: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    modifier: Modifier = Modifier,
    existingKg: Double? = null,
    latestKg: Double? = null,
    isResolving: Boolean = false,
    isSaving: Boolean = false,
    onDateChange: (days: Int) -> Unit = {},
    history: List<BodyweightReading> = emptyList(),
    lastDeleted: BodyweightReading? = null,
    unlockHint: String? = null,
    onDeleteEntry: (LocalDate) -> Unit = {},
    onUndoDelete: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    // A logged value is shown, not replaced by the neutral start; stepping away resets it.
    var weightKg by rememberSaveable(date, existingKg, latestKg, isResolving) {
        mutableDoubleStateOf(existingKg ?: latestKg ?: DEFAULT_BODYWEIGHT_KG)
    }
    var textInput by rememberSaveable(date, existingKg, latestKg, isResolving) {
        mutableStateOf(if (isResolving) "" else formatComputedKg(existingKg ?: latestKg ?: DEFAULT_BODYWEIGHT_KG))
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val parsedInput = textInput.replace(',', '.').toDoubleOrNull()
    val isInputValid = parsedInput != null && parsedInput in MIN_BODYWEIGHT_KG..MAX_BODYWEIGHT_KG
    val showRangeError = !isResolving && textInput.isNotBlank() && !isInputValid
    val effectiveKg = parsedInput?.takeIf { it in MIN_BODYWEIGHT_KG..MAX_BODYWEIGHT_KG } ?: weightKg
    val replacesExisting = existingKg != null && abs(effectiveKg - existingKg) > 0.049
    val latestSummary = when {
        existingKg != null -> "Logged ${formatComputedKg(existingKg)} kg on this day"
        latestKg == null && date == today -> "Not logged today"
        latestKg == null -> null
        date == today -> "Not logged today · last ${formatComputedKg(latestKg)} kg"
        else -> "Last ${formatComputedKg(latestKg)} kg"
    }
    val trendPoints = remember(history) {
        buildBodyweightTrendPoints(history).takeLast(MAX_TREND_POINTS_IN_SHEET)
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Scale,
                subtitle = latestSummary,
                closeContentDescription = "Close bodyweight"
            ) {
                Text(
                    text = "Log bodyweight",
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = if (replacesExisting) "Overwrite" else "Save",
                onPrimaryClick = {
                    val validKg = parsedInput?.takeIf { it in MIN_BODYWEIGHT_KG..MAX_BODYWEIGHT_KG }
                        ?: return@IronLogSheetFooter
                    haptic.perform(TouchRole.COMMIT)
                    onSave(validKg)
                },
                secondaryText = "Cancel",
                onSecondaryClick = onDismiss,
                primaryEnabled = !isResolving && !isSaving && isInputValid
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (unlockHint != null) {
                Surface(
                    shape = GroupShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = unlockHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (trendPoints.isNotEmpty()) {
                BodyweightTrendSection(points = trendPoints)
            }

            val dateLabel = formatBodyweightDateLabel(date = date, today = today)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onDateChange(-1)
                        haptic.perform(TouchRole.TICK)
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showDatePicker = true
                    },
                    shape = PillShape,
                    color = Color.Transparent,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Tomorrow has not happened: a weigh-in cannot belong to it.
                IconButton(
                    onClick = {
                        onDateChange(1)
                        haptic.perform(TouchRole.TICK)
                    },
                    enabled = date.isBefore(today),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (date.isBefore(today)) 1f else 0.38f
                        ),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IronLogSheetSection(title = null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CenteredBodyweightInput(
                        textInput = textInput,
                        onTextChange = { input ->
                            val sanitized = input.replace(',', '.')
                            if (sanitized.isEmpty() || sanitized.matches(BODYWEIGHT_INPUT_REGEX)) {
                                textInput = input
                                sanitized.toDoubleOrNull()?.let { parsed ->
                                    if (parsed in MIN_BODYWEIGHT_KG..MAX_BODYWEIGHT_KG) {
                                        weightKg = parsed
                                    }
                                }
                            }
                        },
                        isError = showRangeError,
                        enabled = !isResolving && !isSaving
                    )

                    if (showRangeError) {
                        Text(
                            text = "Enter a weight between 20 and 300 kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val steppers = listOf(-1.0, -0.1, 0.1, 1.0)
                        steppers.forEach { step ->
                            val label = formatSignedDecimal(step)
                            val stepMagnitude = formatComputedKg(abs(step))
                            val description = if (step > 0) {
                                "Increase bodyweight by $stepMagnitude kg"
                            } else {
                                "Decrease bodyweight by $stepMagnitude kg"
                            }
                            IronLogTertiaryButton(
                                onClick = {
                                    weightKg = ((weightKg + step) * 10.0).roundToLong() / 10.0
                                    if (weightKg < MIN_BODYWEIGHT_KG) weightKg = MIN_BODYWEIGHT_KG
                                    if (weightKg > MAX_BODYWEIGHT_KG) weightKg = MAX_BODYWEIGHT_KG
                                    textInput = formatComputedKg(weightKg)
                                    haptic.perform(TouchRole.TICK)
                                },
                                enabled = !isResolving && !isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { contentDescription = description },
                                height = SecondaryActionHeight,
                                shape = PillShape,
                                border = BorderStroke(0.dp, Color.Transparent),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (replacesExisting && existingKg != null) {
                        Text(
                            text = "Saving replaces the ${formatComputedKg(existingKg)} kg weigh-in already logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (lastDeleted != null) {
                Surface(
                    shape = GroupShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Removed ${formatComputedKg(lastDeleted.kg.toDouble())} kg (${lastDeleted.date.format(DAY_MONTH)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onUndoDelete()
                            },
                            enabled = !isSaving,
                            modifier = Modifier.heightIn(min = SecondaryActionHeight)
                        ) {
                            Text("Undo", fontWeight = FontWeight(650))
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                RecentWeighInsSection(
                    history = history,
                    selectedDate = date,
                    today = today,
                    enabled = !isResolving && !isSaving,
                    onEditEntry = { entryDate ->
                        val diff = ChronoUnit.DAYS.between(date, entryDate).toInt()
                        if (diff != 0) {
                            haptic.perform(TouchRole.TICK)
                            onDateChange(diff)
                        }
                    },
                    onDeleteEntry = { entryDate ->
                        haptic.perform(TouchRole.TICK)
                        onDeleteEntry(entryDate)
                    }
                )
            }
        }
    }
    if (showDatePicker) {
        val context = LocalContext.current
        val configuration = LocalConfiguration.current
        val englishConfiguration = remember(configuration) {
            Configuration(configuration).apply { setLocale(Locale.ENGLISH) }
        }
        val englishContext = remember(context, englishConfiguration) {
            context.createConfigurationContext(englishConfiguration)
        }
        val todayMillis = dateToPickerMillis(today)
        val selectableDates = remember(todayMillis, today.year) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        }
        val draft = rememberDatePickerState(
            initialSelectedDateMillis = dateToPickerMillis(date),
            selectableDates = selectableDates
        )
        CompositionLocalProvider(
            LocalConfiguration provides englishConfiguration,
            LocalContext provides englishContext
        ) {
            DatePickerDialog(
                onDismissRequest = {
                    haptic.perform(TouchRole.TICK)
                    showDatePicker = false
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            draft.selectedDateMillis?.let { ms ->
                                val picked = pickerMillisToDate(ms)
                                if (!picked.isAfter(today)) {
                                    val diff = ChronoUnit.DAYS.between(date, picked).toInt()
                                    if (diff != 0) {
                                        onDateChange(diff)
                                    }
                                }
                            }
                            showDatePicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("OK", fontWeight = FontWeight(650))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showDatePicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("Cancel")
                    }
                },
                shape = DialogShape
            ) {
                CompositionLocalProvider(
                    LocalConfiguration provides englishConfiguration,
                    LocalContext provides englishContext
                ) {
                    DatePicker(state = draft)
                }
            }
        }
    }
}

@Composable
private fun CenteredBodyweightInput(
    textInput: String,
    onTextChange: (String) -> Unit,
    isError: Boolean,
    enabled: Boolean
) {
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        isFocused -> MaterialTheme.colorScheme.primary
        else -> ControlOutline
    }
    val borderWidth = if (isFocused || isError) 2.dp else 1.dp

    Surface(
        shape = IronLogTextFieldShape,
        color = Color.Transparent,
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .widthIn(min = 180.dp)
            .heightIn(min = 56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                focusRequester.requestFocus()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = textInput,
                onValueChange = onTextChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .width(IntrinsicSize.Min)
                    .widthIn(min = 24.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { isFocused = it.isFocused }
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "kg",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BodyweightTrendSection(points: List<BodyweightTrendPoint>) {
    val haptic = LocalHapticFeedback.current
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val active = selectedIndex?.let { points.getOrNull(it) } ?: points.last()
    val allVals = remember(points) { points.flatMap { listOf(it.rawKg, it.trendKg) } }
    val minKg = remember(allVals) { allVals.minOrNull() ?: 0f }
    val maxKg = remember(allVals) { allVals.maxOrNull() ?: 0f }
    val mid = (minKg + maxKg) / 2f
    val span = maxOf(maxKg - minKg, 1.0f)
    val scaleLow = mid - span / 2f
    val scaleHigh = mid + span / 2f
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant
    val lineColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.14f)
    val density = LocalDensity.current

    IronLogSheetSection(title = "Bodyweight · 7d trend") {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedIndex != null) {
                        "${active.date.format(DAY_MONTH)} · ${formatComputedKg(active.rawKg.toDouble())}\u00A0kg"
                    } else {
                        "Trend ${formatComputedKg(active.trendKg.toDouble())}\u00A0kg"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                val rightText = if (selectedIndex != null) {
                    "7d ${formatComputedKg(active.trendKg.toDouble())}\u00A0kg"
                } else if (points.size >= 2) {
                    formatDeltaKg(points.last().trendKg - points.first().trendKg)
                } else null
                if (rightText != null) {
                    Text(
                        text = rightText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(96.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.widthIn(min = 36.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = formatComputedKg(scaleHigh.toDouble()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = formatComputedKg(scaleLow.toDouble()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = "Bodyweight 7-day trend chart with ${points.size} weigh-ins"
                        }
                        .pointerInput(points) {
                            val pad = with(density) { 8.dp.toPx() }
                            detectTapGestures { offset ->
                                val idx = nearestChartPointIndex(offset.x, size.width.toFloat(), pad, points.size)
                                haptic.perform(TouchRole.TICK)
                                selectedIndex = if (selectedIndex == idx) null else idx
                            }
                        }
                        .pointerInput(points) {
                            val pad = with(density) { 8.dp.toPx() }
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val idx = nearestChartPointIndex(offset.x, size.width.toFloat(), pad, points.size)
                                    if (selectedIndex != idx) {
                                        haptic.perform(TouchRole.TICK)
                                        selectedIndex = idx
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    val idx = nearestChartPointIndex(change.position.x, size.width.toFloat(), pad, points.size)
                                    if (selectedIndex != idx) {
                                        haptic.perform(TouchRole.TICK)
                                        selectedIndex = idx
                                    }
                                }
                            )
                        }
                ) {
                    val pad = 8.dp.toPx()
                    val usableWidth = (size.width - pad * 2).coerceAtLeast(0f)
                    val usableHeight = (size.height - pad * 2).coerceAtLeast(0f)
                    listOf(pad, pad + usableHeight / 2f, pad + usableHeight).forEach { y ->
                        drawLine(
                            color = gridColor,
                            start = Offset(pad, y),
                            end = Offset(size.width - pad, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    fun yFor(kg: Float): Float {
                        val frac = ((kg - scaleLow) / span).coerceIn(0f, 1f)
                        return pad + (1f - frac) * usableHeight
                    }
                    val stepX = if (points.size > 1) usableWidth / (points.size - 1) else 0f
                    val rawOffsets = points.mapIndexed { i, pt ->
                        val x = if (points.size > 1) pad + i * stepX else size.width / 2f
                        Offset(x, yFor(pt.rawKg))
                    }
                    val trendOffsets = points.mapIndexed { i, pt ->
                        val x = if (points.size > 1) pad + i * stepX else size.width / 2f
                        Offset(x, yFor(pt.trendKg))
                    }

                    rawOffsets.forEach { pt ->
                        drawCircle(
                            color = dotColor.copy(alpha = 0.55f),
                            radius = 3.dp.toPx(),
                            center = pt
                        )
                    }

                    if (trendOffsets.size >= 2) {
                        val path = Path().apply {
                            moveTo(trendOffsets.first().x, trendOffsets.first().y)
                            trendOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                    drawCircle(
                        color = primaryColor,
                        radius = 3.5.dp.toPx(),
                        center = trendOffsets.last()
                    )

                    val scrubIdx = selectedIndex
                    if (scrubIdx != null && scrubIdx in rawOffsets.indices) {
                        val rawPt = rawOffsets[scrubIdx]
                        drawLine(
                            color = primaryColor.copy(alpha = 0.5f),
                            start = Offset(rawPt.x, pad),
                            end = Offset(rawPt.x, size.height - pad),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.25f),
                            radius = 6.dp.toPx(),
                            center = rawPt
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 3.5.dp.toPx(),
                            center = rawPt
                        )
                    }
                }
            }

            if (points.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 44.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().date.format(DAY_MONTH),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = points.last().date.format(DAY_MONTH),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentWeighInsSection(
    history: List<BodyweightReading>,
    selectedDate: LocalDate,
    today: LocalDate,
    enabled: Boolean,
    onEditEntry: (LocalDate) -> Unit,
    onDeleteEntry: (LocalDate) -> Unit
) {
    val recent = remember(history) { history.sortedByDescending { it.date }.take(MAX_RECENT_WEIGH_INS) }
    IronLogSheetSection(title = "Recent weigh-ins") {
        recent.forEachIndexed { index, entry ->
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            val label = formatBodyweightDateLabel(date = entry.date, today = today)
            val isSelected = entry.date == selectedDate
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClickLabel = "Edit weigh-in for $label"
                    ) { onEditEntry(entry.date) }
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "${formatComputedKg(entry.kg.toDouble())}\u00A0kg",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { onDeleteEntry(entry.date) },
                    enabled = enabled,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Trash2,
                        contentDescription = "Delete weigh-in for $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun formatBodyweightDateLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today, " + date.format(DAY_MONTH)
    today.minusDays(1) -> "Yesterday, " + date.format(DAY_MONTH)
    else -> date.format(WEEKDAY_DAY_MONTH)
}

private val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val WEEKDAY_DAY_MONTH: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
