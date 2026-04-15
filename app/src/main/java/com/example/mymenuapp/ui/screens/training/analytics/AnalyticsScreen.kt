package com.example.mymenuapp.ui.screens.training.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FileDownload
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.mymenuapp.data.local.AnalyticsDao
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
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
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
                IconButton(onClick = { /* TODO: Export */ }) {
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Faste kontroller over pageren
                PeriodSelector(
                    selected = uiState.selectedPeriod,
                    onSelect = { viewModel.onEvent(AnalyticsEvent.SelectPeriod(it)) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ExerciseSelector(
                    exercises = uiState.availableExercises,
                    selectedId = uiState.selectedExerciseId,
                    onSelect = { viewModel.onEvent(AnalyticsEvent.SelectExercise(it)) }
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Pager med grafer
                val pagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { 4 } // Volume, 1RM, Heatmap
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Top
                ) { page ->
                    when (page) {
                        0 -> VolumeChartPage(uiState, viewModel)
                        1 -> OneRMChartPage(uiState, viewModel)
                        2 -> MuscleHeatmapPage(uiState)
                        3 -> FatigueTrendPage(uiState, viewModel)
                    }
                }

                // Sideindikator (prikker)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(4) { index ->
                        val color = if (pagerState.currentPage == index)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Insight card (altid synligt under pageren)
                InsightCard(
                    workoutCount = uiState.workoutCount,
                    volumeChangePercent = uiState.volumeChangePercent,
                    oneRMChange = uiState.oneRMChangeKg,
                    stagnationStatus = uiState.stagnationStatus,
                    motivationalText = uiState.motivationalText
                )
            }
        }
    }
}

@Composable
private fun VolumeChartPage(uiState: AnalyticsUiState, viewModel: AnalyticsViewModel) {
    if (uiState.hasVolumeData) {
        ChartCard(title = "Weekly Volume (tons)") {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberColumnCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(
                            color = MaterialTheme.colorScheme.onSurface,
                            textSize = 12.sp
                        ),
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberTextComponent(
                            color = MaterialTheme.colorScheme.onSurface,
                            textSize = 12.sp
                        ),
                        tickLength = 0.dp,
                        valueFormatter = CartesianValueFormatter { _, value, _ ->
                            uiState.volumeXLabels.getOrNull(value.toInt()) ?: ""
                        }
                    )
                ),
                modelProducer = viewModel.volumeModelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    } else {
        EmptyChartPlaceholder("No volume data in selected period")
    }
}

@Composable
private fun OneRMChartPage(uiState: AnalyticsUiState, viewModel: AnalyticsViewModel) {
    if (uiState.hasOneRMData && uiState.selectedExerciseId != null) {
        ChartCard(title = "Estimated 1RM Trend (kg)") {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberTextComponent(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        valueFormatter = CartesianValueFormatter { _, value, _ ->
                            uiState.oneRMXLabels.getOrNull(value.toInt()) ?: ""
                        }
                    )
                ),
                modelProducer = viewModel.oneRMModelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    } else {
        EmptyChartPlaceholder("Select an exercise with 1RM data")
    }
}

@Composable
private fun MuscleHeatmapPage(uiState: AnalyticsUiState) {
    if (uiState.muscleHeatmap.isNotEmpty()) {
        MuscleHeatmapCard(entries = uiState.muscleHeatmap)
    } else {
        EmptyChartPlaceholder("No muscle volume data this week")
    }
}

@Composable
private fun EmptyChartPlaceholder(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .padding(16.dp),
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
                .menuAnchor(
                    type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                    enabled = true
                )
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
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        // FIX 3: Solid baggrund + Border for max kontrast
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@Composable
private fun FatigueTrendPage(uiState: AnalyticsUiState, viewModel: AnalyticsViewModel) {
    if (uiState.hasFatigueData && uiState.selectedExerciseId != null) {
        ChartCard(title = "Fatigue Trend (% drop from PR)") {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        valueFormatter = { _, value, _ ->  // Tredje parameter (Axis.Position.Vertical?) ignoreres
                            "${String.format(Locale.US, "%.0f", value)}%"
                        }
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        label = rememberTextComponent(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        valueFormatter = CartesianValueFormatter { _, value, _ ->
                            uiState.fatigueXLabels.getOrNull(value.toInt()) ?: ""
                        }
                    )
                ),
                modelProducer = viewModel.fatigueModelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
            // Farveforklaring
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(Color(0xFF16A34A), "Neutral (> -3%)")
                LegendItem(Color(0xFFEAB308), "Warning (-3% to -7%)")
                LegendItem(Color(0xFFE53935), "Critical (< -7%)")
            }
        }
    } else {
        EmptyChartPlaceholder("Select an exercise with fatigue data")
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
private fun InsightCard(
    workoutCount: Int,
    volumeChangePercent: Float,
    oneRMChange: Float,
    stagnationStatus: StagnationStatus,
    motivationalText: String
) {
    val (stagnationColor, stagnationIcon) = when (stagnationStatus) {
        StagnationStatus.PROGRESSING ->
            Color(0xFF16A34A) to Icons.AutoMirrored.Filled.TrendingUp

        StagnationStatus.PLATEAU ->
            MaterialTheme.colorScheme.tertiary to Icons.AutoMirrored.Filled.TrendingFlat

        StagnationStatus.SLOWING ->
            MaterialTheme.colorScheme.tertiary to Icons.AutoMirrored.Filled.TrendingFlat

        StagnationStatus.REGRESSING ->
            MaterialTheme.colorScheme.error to Icons.AutoMirrored.Filled.TrendingDown

        else ->
            MaterialTheme.colorScheme.onSurfaceVariant to Icons.AutoMirrored.Filled.TrendingFlat
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        // FIX 3: Solid baggrund + Border for max kontrast
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Insights", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InsightStat(
                    label = "Volume change",
                    value = "${if (volumeChangePercent >= 0) "+" else ""}${
                        String.format(Locale.US, "%.1f", volumeChangePercent)
                    }%"
                )
                InsightStat(
                    label = "Workouts",
                    value = workoutCount.toString()
                )
                InsightStat(
                    label = "1RM change",
                    value = "${if (oneRMChange >= 0) "+" else ""}${
                        String.format(Locale.US, "%.1f", oneRMChange)
                    } kg"
                )
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = stagnationColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        stagnationIcon,
                        contentDescription = null,
                        tint = stagnationColor,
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
private fun InsightStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}