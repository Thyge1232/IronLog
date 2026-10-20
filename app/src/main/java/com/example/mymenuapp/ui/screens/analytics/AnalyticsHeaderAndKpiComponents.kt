package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.FormGapCalculator
import com.example.mymenuapp.domain.ReadinessIcon
import com.example.mymenuapp.domain.ReadinessVerdict
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.MetaBadges
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.toSignalRole
import java.util.Locale

/**
 * Delta figure under the verdict; modifier allocates column width.
 */
@Composable
internal fun KpiTile(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
) {
    val (numberPart, unitPart) = remember(value) {
        val trimmed = value.trim()
        val match = Regex("""^([^\d]*\d+(?:[.,]\d+)?)\s*(.*)$""").matchEntire(trimmed)
        if (match != null && match.groupValues[2].isNotEmpty()) {
            match.groupValues[1] to match.groupValues[2]
        } else {
            trimmed to ""
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = numberPart,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = color
            )
            if (unitPart.isNotEmpty()) {
                Spacer(Modifier.width(2.dp))
                Text(
                    text = unitPart,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (sublabel != null) {
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    lineHeight = 14.sp
                ),
                // onSurfaceVariant secondary role without extra alpha (contrast >= 4.5:1 floor).
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                // Min 2 lines so period labels do not truncate comparison baseline.
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Resolves color for delta value with optional neutral deadband.
 */
@Composable
internal fun kpiDeltaColor(
    delta: Float,
    higherIsBetter: Boolean = true,
    neutralBand: Float = 0f
): Color {
    if (neutralBand > 0f && kotlin.math.abs(delta) <= neutralBand) {
        return MaterialTheme.colorScheme.onSurface
    }
    val role = signalRoleForDelta(delta.toDouble(), higherIsBetter)
    // Neutral role retains onSurface for legibility; signals use onTint/base.
    return if (role == SignalRole.NEUTRAL) MaterialTheme.colorScheme.onSurface
    else signalPalette(role).base
}

@Composable
internal fun CoachCornerCard(
    verdict: ReadinessVerdict,
    kpiData: AnalyticsKpiData,
    modifier: Modifier = Modifier
) {
    // Maps readiness tone to shared signal role.
    val verdictPalette = signalPalette(verdict.tone.toSignalRole())
    val tint = verdictPalette.base
    val onTint = verdictPalette.onTint
    val verdictIcon = when (verdict.icon) {
        ReadinessIcon.TREND_UP -> Icons.AutoMirrored.Filled.TrendingUp
        ReadinessIcon.TREND_DOWN -> Icons.AutoMirrored.Filled.TrendingDown
        ReadinessIcon.TREND_FLAT -> Icons.AutoMirrored.Filled.TrendingFlat
        ReadinessIcon.SPEED -> Icons.Default.Speed
    }
    // Recovery channel overrides the strip only when fatigue is critical.
    val highFatigue =
        kpiData.formGapReliable && kpiData.fatiguePercent > FormGapCalculator.HIGH_GAP_PERCENT
    val fatiguePalette = signalPalette(SignalRole.WARNING)
    val stripTint = if (highFatigue) fatiguePalette.base else tint
    val stripFg = if (highFatigue) fatiguePalette.onTint else onTint
    val stripIcon = if (highFatigue) Icons.Default.Speed else verdictIcon
    // Threshold interpolated from HIGH_GAP_PERCENT constant.
    val stripText = if (highFatigue) {
        "High fatigue (>${FormGapCalculator.HIGH_GAP_PERCENT.toInt()}%) — recover"
    } else verdict.headline
    // One band for label arrow and value colour.
    val volumeBand = 5f
    // Expected volume drop in deload is neutralized.
    val volColor = if (kpiData.expectedVolumeDrop) MaterialTheme.colorScheme.onSurface
    else kpiDeltaColor(kpiData.volumeChangePercent, neutralBand = volumeBand)
    val oneRmColor = kpiDeltaColor(kpiData.oneRMChangeKg)
    // Dash when there is no previous baseline period.
    val volText = remember(kpiData) {
        if (!kpiData.hasPreviousBaseline) "—"
        else "${if (kpiData.volumeChangePercent >= 0) "+" else ""}${String.format(Locale.US, "%.1f", kpiData.volumeChangePercent)}%"
    }
    val oneRMText = remember(kpiData) {
        if (!kpiData.hasPreviousBaseline) "—"
        else "${if (kpiData.oneRMChangeKg >= 0) "+" else ""}${String.format(Locale.US, "%.1f", kpiData.oneRMChangeKg)}kg"
    }
    val fatigueText = remember(kpiData) { "${String.format(Locale.US, "%.1f", kpiData.fatiguePercent)}%" }
    val baseLabel = remember(kpiData) {
        when {
            !kpiData.hasPreviousBaseline -> "no earlier data"
            kpiData.baselineWeeks > 0 -> "vs prev ${kpiData.baselineWeeks}w"
            else -> null
        }
    }
    // Card scope is pinned in top filter bar.
    AnalyticsCard(modifier = modifier, title = "Coach's Corner") {
        Column {
            // Consolidated single verdict surface with tone-based tint.
            Surface(shape = MaterialTheme.shapes.small, color = stripTint.copy(alpha = 0.12f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(stripIcon, contentDescription = null, tint = stripFg, modifier = Modifier.size(28.dp))
                    Column {
                        // Verdict headline capped to 2 lines with ellipsis.
                        Text(
                            text = stripText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = stripFg,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = verdict.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            // Divider + KPI footer
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiTile(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 96.dp),
                    // Tonnage delta vs previous baseline period.
                    label = when {
                        kpiData.volumeChangePercent > volumeBand -> "Tonnage ▲"
                        kpiData.volumeChangePercent < -volumeBand -> "Tonnage ▼"
                        else -> "Tonnage Δ"
                    },
                    value = volText,
                    sublabel = baseLabel,
                    color = volColor
                )
                KpiTile(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 96.dp),
                    // Trend delta in daily top-set e1RM.
                    label = when {
                        kpiData.oneRMChangeKg > 0 -> "Trend ▲"
                        kpiData.oneRMChangeKg < 0 -> "Trend ▼"
                        else -> "Trend Δ"
                    },
                    value = oneRMText,
                    sublabel = baseLabel,
                    color = oneRmColor
                )
                KpiTile(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 96.dp),
                    label = "Form Gap",
                    value = fatigueText,
                    // Acute vs chronic comparison.
                    sublabel = "vs baseline",
                    // Fatigue alert thresholds based on FormGapCalculator.
                    color = when {
                        !kpiData.formGapReliable -> signalPalette(SignalRole.NEUTRAL).base
                        kpiData.fatiguePercent > FormGapCalculator.NOTABLE_GAP_PERCENT ->
                            signalPalette(SignalRole.WARNING).base
                        else -> signalPalette(SignalRole.SUCCESS).base
                    }
                )
            }
        }
    }
}

/** Two-line pinned header: title + actions (56dp), then tab segments + period (48dp). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnalyticsHeader(
    title: String,
    titleMuted: Boolean,
    onTitleClick: (() -> Unit)?,
    tabLabels: List<String>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    selectedPeriod: ChartPeriod,
    onSelectPeriod: (ChartPeriod) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = SecondaryActionHeight)
                        .clip(RoundedCornerShape(50))
                        .then(if (onTitleClick != null) Modifier.clickable(onClick = onTitleClick) else Modifier)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (titleMuted) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (onTitleClick != null) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Change exercise",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp).size(24.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight)
                    .padding(start = ScreenPadding, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    tabLabels.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { onSelectTab(index) },
                            shape = SegmentedButtonDefaults.itemShape(index, tabLabels.size)
                        ) {
                            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                PeriodPicker(selectedPeriod = selectedPeriod, onSelectPeriod = onSelectPeriod)
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Dropdown selector for analytics time window (ChartPeriod).
 */
@Composable
internal fun PeriodPicker(
    selectedPeriod: ChartPeriod,
    onSelectPeriod: (ChartPeriod) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable {
                    haptic.perform(TouchRole.TICK)
                    expanded = true
                }
                // SecondaryActionHeight ensures full 48dp minimum touch target.
                .heightIn(min = SecondaryActionHeight)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .semantics { contentDescription = "Period: ${selectedPeriod.label}" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedPeriod.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ChartPeriod.entries.forEach { period ->
                DropdownMenuItem(
                    text = { Text(period.label) },
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelectPeriod(period)
                        expanded = false
                    },
                    trailingIcon = {
                        // Trailing checkmark indicates currently selected period.
                        if (period == selectedPeriod) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnalyticsExercisePickerSheet(
    exercises: List<ExerciseOption>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(exercises, searchQuery) {
        val base = if (searchQuery.isBlank()) exercises
        else exercises.filter { it.name.contains(searchQuery, ignoreCase = true) }
        base.sortedWith(compareByDescending<ExerciseOption> { it.sessionCount > 0 }.thenBy { it.name })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                // imePadding ensures keyboard does not obscure search results.
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Standard IronLogSheetHeader with close button.
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close exercise picker"
            ) {
                Text(
                    "Select Exercise",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Text(
                    // Trained-in-period out of total exercise count.
                    "${exercises.count { it.sessionCount > 0 }}/${exercises.size} with data",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IronLogTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                placeholder = { Text("Search exercises...") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        // Distinguishes empty library from no search matches.
                        text = if (searchQuery.isBlank()) "No exercises in your library yet" else "No match for \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // Grid fills remaining sheet height without arbitrary dp caps.
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val isSelected = ex.id == selectedId
                        Card(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onSelect(ex.id)
                            },
                            shape = IronLogCompactShape,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (isSelected) BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.primary
                            ) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .semantics {
                                    stateDescription = if (isSelected) "Selected" else "Not selected"
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 12.dp,
                                    vertical = 8.dp
                                )
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = ex.name, style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    // Single-select indicator dot.
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .border(
                                                width = 2.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(
                                                        MaterialTheme.colorScheme.primary,
                                                        CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MetaBadges(equipment = ex.equipment, brand = ex.brand)
                                    if (ex.sessionCount > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${ex.sessionCount}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = DataFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        // Exercises without data remain searchable with "no data" badge.
                                        Text(
                                            text = "no data",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
