package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.screens.training.program.create.horizontalFadeEdges
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalGreen
import com.example.mymenuapp.ui.theme.SignalOrange
import com.example.mymenuapp.ui.theme.SignalRed
import com.example.mymenuapp.ui.theme.SignalYellow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val PAGER_PAGE_COUNT = 2000
const val PAGER_CENTER = 1000





@Composable
fun NoWorkoutContent(date: LocalDate, isToday: Boolean, onStart: () -> Unit, onImportFromProgram: () -> Unit, onCopyFromHistory: () -> Unit) {
    val formatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
    Column(modifier = Modifier.fillMaxSize().padding(EmptyStatePadding),verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = if (isToday) "No workout planned" else "Rest day", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(text = if (isToday) "Start a session or import a plan" else date.format(formatter), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        if (isToday) {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) { Text("START NEXT WORKOUT", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onCopyFromHistory, modifier = Modifier.fillMaxWidth().height(SecondaryActionHeight)) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Copy from History") }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onImportFromProgram, modifier = Modifier.fillMaxWidth().height(SecondaryActionHeight)) { Icon(Icons.AutoMirrored.Filled.List, null); Spacer(Modifier.width(8.dp)); Text("Import from Templates") }
        }
    }
}

@Composable
fun WeeklyVolumeBar(viewModel: WorkoutSessionViewModel) {
    val muscleVolumes by viewModel.muscleVolumes.collectAsStateWithLifecycle()
    if (muscleVolumes.isEmpty()) return

    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        val count = muscleVolumes.size
        val spacing = 8.dp
        val innerPadding = ScreenPadding
        val available = maxWidth - (innerPadding * 2)
        val minItemWidth = 64.dp

        val fitsWithoutScroll = count > 0 &&
                (count * minItemWidth + (count - 1) * spacing) <= available
        val itemWidth = if (fitsWithoutScroll) {
            (available - (count - 1) * spacing) / count.toFloat()
        } else {
            minItemWidth
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!fitsWithoutScroll) Modifier
                        .horizontalFadeEdges(MaterialTheme.colorScheme.surface) // U2: FØR scroll; surface = parent-container
                        .horizontalScroll(scrollState)
                    else Modifier
                )
                .padding(horizontal = innerPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            muscleVolumes.forEach { vol ->
                val target = vol.weeklyTarget
                val done = vol.hardSetsDone
                val progress = if (target > 0) done.toFloat() / target else 0f

                val color = when {
                    progress <= 0f -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    progress > 1.3f -> SignalOrange
                    progress < 0.5f -> lerp(SignalRed, SignalYellow, progress * 2f)
                    else -> lerp(SignalYellow, SignalGreen, ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f))
                }

                val label = if (target > 0) {
                    "${vol.muscleGroup.name.take(3).uppercase()} $done/$target"
                } else {
                    vol.muscleGroup.name.take(3).uppercase()
                }
                Column(
                    modifier = Modifier.width(itemWidth),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = color,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePickerBottomSheet(
    programsWithDays: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>>,
    onDismiss: () -> Unit,
    onSelect: (WorkoutDayTemplate) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = SheetPadding).padding(bottom = 32.dp)) {
            Text("Select Training Day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
            programsWithDays.forEach { (program, days) ->
                if (days.isEmpty()) return@forEach
                Text(text = program.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp))
                days.forEach { day ->
                    Surface(onClick = { onSelect(day); onDismiss() }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Row(modifier = Modifier.fillMaxWidth().padding(BottomBarPadding), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = day.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = DividerDefaults.Thickness, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}