package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.StagnationStatus
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val kpiData by viewModel.kpiData.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.onEvent(AnalyticsEvent.Refresh) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
                IconButton(onClick = { /* Export */ }) {
                    Icon(Icons.Default.FileDownload, contentDescription = "Export data")
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PeriodSelector(
                            selected = uiState.selectedPeriod,
                            onSelect = { viewModel.onEvent(AnalyticsEvent.SelectPeriod(it)) }
                        )
                        ExerciseSelector(
                            exercises = uiState.availableExercises,
                            selectedId = uiState.selectedExerciseId,
                            onSelect = { viewModel.onEvent(AnalyticsEvent.SelectExercise(it)) }
                        )
                        BaselineControl(
                            baselineActive = uiState.baselineActive,
                            onToggleBaseline = { viewModel.toggleBaseline() }
                        )
                    }
                }

                item {
                    AtAGlanceRow(kpiData = kpiData)
                }

                item {
                    CombinedStrengthVolumeChart(
                        uiState = uiState,
                        volumeModelProducer = viewModel.volumeModelProducer,
                        strengthModelProducer = viewModel.oneRMModelProducer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                item {
                    MuscleHeatmapSection(
                        title = if (uiState.muscleHeatmapIsCurrentWeek) "Muscle Balance (This Week)"
                        else "Muscle Balance (Last Week)",
                        entries = uiState.muscleHeatmap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                item {
                    FatigueTrendSection(
                        uiState = uiState,
                        modelProducer = viewModel.fatigueModelProducer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                item {
                    CoachCornerCard(
                        stagnationStatus = uiState.stagnationStatus,
                        motivationalText = uiState.motivationalText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

            }
        }
    }
}


@Composable
private fun AtAGlanceRow(kpiData: AnalyticsKpiData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KpiTile(
                label = "Vol Δ",
                value = "${if (kpiData.volumeChangePercent >= 0) "+" else ""}${
                    String.format(
                        Locale.US,
                        "%.1f",
                        kpiData.volumeChangePercent
                    )
                }%",
                color = when {
                    kpiData.volumeChangePercent > 5 -> Color(0xFF16A34A)
                    kpiData.volumeChangePercent < -5 -> Color(0xFFE53935)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            KpiTile(
                label = "1RM Δ",
                value = "${if (kpiData.oneRMChangeKg >= 0) "+" else ""}${
                    String.format(
                        Locale.US,
                        "%.1f",
                        kpiData.oneRMChangeKg
                    )
                }kg",
                color = when {
                    kpiData.oneRMChangeKg > 0 -> Color(0xFF16A34A)
                    kpiData.oneRMChangeKg < 0 -> Color(0xFFE53935)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            KpiTile(
                label = "Sessions",
                value = kpiData.workoutCount.toString(),
                color = MaterialTheme.colorScheme.onSurface
            )
            KpiTile(
                label = "Fatigue",
                value = "${String.format(Locale.US, "%.1f", kpiData.fatiguePercent)}%",
                color = when {
                    kpiData.fatiguePercent < -7 -> Color(0xFFE53935)
                    kpiData.fatiguePercent < -3 -> Color(0xFFEAB308)
                    else -> Color(0xFF16A34A)
                }
            )
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BaselineControl(baselineActive: Boolean, onToggleBaseline: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        FilterChip(
            selected = baselineActive,
            onClick = onToggleBaseline,
            label = { Text("Lock Baseline") },
            leadingIcon = {
                Icon(
                    if (baselineActive) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        )
    }
}

@Composable
private fun CombinedStrengthVolumeChart(
    uiState: AnalyticsUiState,
    volumeModelProducer: CartesianChartModelProducer,
    strengthModelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier
) {
    // Vis kun kortet hvis der er data
    if (!uiState.hasVolumeData && !uiState.hasOneRMData) {
        EmptyChartPlaceholder("No data for selected period")
        return
    }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Strength & Volume Correlation",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (uiState.hasOneRMData) {
                Text(
                    "1RM Trend",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(),
                        startAxis = VerticalAxis.rememberStart(
                            label = rememberTextComponent(color = MaterialTheme.colorScheme.onSurface)
                        ),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            label = rememberTextComponent(color = MaterialTheme.colorScheme.onSurface),
                            valueFormatter = CartesianValueFormatter { _, value, _ ->
                                // Returner ALTID en streng – aldrig tom
                                uiState.oneRMXLabels.getOrElse(value.toInt()) { " " }
                            }
                        )
                    ),
                    modelProducer = strengthModelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
                Spacer(Modifier.height(8.dp))
            }
            if (uiState.hasVolumeData) {
                Text(
                    "Volume (tons)",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberColumnCartesianLayer(),
                        startAxis = VerticalAxis.rememberStart(
                            label = rememberTextComponent(color = MaterialTheme.colorScheme.onSurface)
                        ),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            label = rememberTextComponent(color = MaterialTheme.colorScheme.onSurface),
                            valueFormatter = CartesianValueFormatter { _, value, _ ->
                                uiState.volumeXLabels.getOrElse(value.toInt()) { " " }
                            }
                        )
                    ),
                    modelProducer = volumeModelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
        }
    }
}

@Composable
private fun MuscleHeatmapSection(title: String, entries: List<MuscleHeatmapEntry>, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) {
        EmptyChartPlaceholder("No muscle volume data this week", modifier)
        return
    }
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            entries.forEach { entry ->
                MuscleHeatmapRow(entry)
                Spacer(Modifier.height(8.dp))
            }
            // Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "LOW",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0.1f, 0.35f, 0.6f, 0.8f, 1.0f).forEach { intensity ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(
                                    heatColor(
                                        intensity,
                                        MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    "HIGH",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FatigueTrendSection(
    uiState: AnalyticsUiState,
    modelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier
) {
    if (!uiState.hasFatigueData) {
        EmptyChartPlaceholder("No fatigue data yet", modifier)
        return
    }
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Fatigue Trend (% drop from PR)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(color = MaterialTheme.colorScheme.onSurface),
                        valueFormatter = { _, value, _ ->
                            "${
                                String.format(
                                    Locale.US,
                                    "%.0f",
                                    value
                                )
                            }%"
                        }
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberTextComponent(color = MaterialTheme.colorScheme.onSurface),
                        valueFormatter = CartesianValueFormatter { _, value, _ ->
                            uiState.fatigueXLabels.getOrElse(value.toInt()) { " " }
                        }
                    )
                ),
                modelProducer = modelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
            // Farveforklaring (uændret)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(Color(0xFF16A34A), "Neutral (> -3%)")
                LegendItem(Color(0xFFEAB308), "Warning (-3% to -7%)")
                LegendItem(Color(0xFFE53935), "Critical (< -7%)")
            }
        }
    }
}

@Composable
private fun CoachCornerCard(
    stagnationStatus: StagnationStatus,
    motivationalText: String,
    modifier: Modifier = Modifier
) {
    val (statusColor, statusIcon) = when (stagnationStatus) {
        StagnationStatus.PROGRESSING -> Color(0xFF16A34A) to Icons.AutoMirrored.Filled.TrendingUp
        StagnationStatus.PLATEAU -> MaterialTheme.colorScheme.tertiary to Icons.AutoMirrored.Filled.TrendingFlat
        StagnationStatus.SLOWING -> MaterialTheme.colorScheme.tertiary to Icons.AutoMirrored.Filled.TrendingFlat
        StagnationStatus.REGRESSING -> MaterialTheme.colorScheme.error to Icons.AutoMirrored.Filled.TrendingDown
        else -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.AutoMirrored.Filled.TrendingFlat
    }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Coach's Corner", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = MaterialTheme.shapes.small,
                color = statusColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = motivationalText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodSelector(selected: ChartPeriod, onSelect: (ChartPeriod) -> Unit) {
    val periods = listOf(
        ChartPeriod.LAST_4_WEEKS to "4 weeks",
        ChartPeriod.LAST_3_MONTHS to "3 months",
        ChartPeriod.LAST_YEAR to "1 year"
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(periods.size) { index ->
            val (period, label) = periods[index]
            FilterChip(
                selected = selected == period,
                onClick = { onSelect(period) },
                label = { Text(label) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseSelector(
    exercises: List<ExerciseOption>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = exercises.find { it.id == selectedId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selected?.name ?: "Select exercise",
            onValueChange = {},
            readOnly = true,
            label = { Text("Exercise for 1RM graph") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)


        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            exercises.forEach { exercise ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (exercise.isBigThree) {
                                Text("★ ", color = MaterialTheme.colorScheme.primary)
                            }
                            Text(exercise.name)
                        }
                    },
                    onClick = {
                        onSelect(exercise.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EmptyChartPlaceholder(message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp),  // fast højde
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────────
// Muscle Heatmap helper functions (kopieret fra MuscleHeatmapCard.kt for synlighed)
// ────────────────────────────────────────────────────────────────────────────────
@Composable
private fun MuscleHeatmapRow(entry: MuscleHeatmapEntry) {
    val progress = (entry.hardSets.toFloat() / entry.weeklyTarget.toFloat()).coerceIn(0f, 1.2f)
    val emptyColor = MaterialTheme.colorScheme.outlineVariant
    val color = heatColor(progress, emptyColor)
    val label = muscleGroupLabel(entry.muscleGroup)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(90.dp),
            color = MaterialTheme.colorScheme.onSurface
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(emptyColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((entry.hardSets.toFloat() / entry.weeklyTarget).coerceAtMost(1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${entry.hardSets}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End,
            color = if (entry.hardSets >= entry.weeklyTarget) color else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun heatColor(intensity: Float, emptyColor: Color): Color {
    val low = Color(0xFF1565C0)
    val mid = Color(0xFF43A047)
    val high = Color(0xFFE53935)
    return when {
        intensity <= 0f -> emptyColor
        intensity < 0.5f -> lerp(low, mid, intensity * 2f)
        else -> lerp(mid, high, (intensity - 0.5f) * 2f)
    }
}

private fun muscleGroupLabel(group: MuscleGroup): String = when (group) {
    MuscleGroup.CHEST -> "Chest"
    MuscleGroup.BACK -> "Back"
    MuscleGroup.QUADS -> "Quads"
    MuscleGroup.HAMSTRINGS -> "Hamstrings"
    MuscleGroup.GLUTES -> "Glutes"
    MuscleGroup.SHOULDERS -> "Shoulders"
    MuscleGroup.TRICEPS -> "Triceps"
    MuscleGroup.BICEPS -> "Biceps"
    MuscleGroup.CALVES -> "Calves"
    MuscleGroup.CORE -> "Core"
    else -> group.name.lowercase().replaceFirstChar { it.uppercase() }
}