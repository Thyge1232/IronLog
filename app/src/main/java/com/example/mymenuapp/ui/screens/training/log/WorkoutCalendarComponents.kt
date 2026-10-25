package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import com.composables.icons.lucide.CalendarPlus
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.displayName
// LX20: delt scrollAwareFadeEdges fra ui/components/FadeEdges.kt; kaldet sætter absolut bredde.
// Se docs/arkiv/2026-08-09/ledgers/modelsheet-loggings/implementation_log.md (LX20).
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.IronLogDataLabel
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val PAGER_PAGE_COUNT = 2000
const val PAGER_CENTER = 1000


@Composable
fun NoWorkoutContent(
    date: LocalDate,
    isToday: Boolean,
    isFuture: Boolean,
    plannedDayType: String?,
    rotationDays: Int,
    onStart: () -> Unit,
    onImportFromProgram: () -> Unit,
    onCopyFromHistory: () -> Unit,
    onGoToToday: () -> Unit
) {
    val formattedDate = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
    }
    val wasPlanned = !isToday && !isFuture
    val subtitle = when {
        wasPlanned && !plannedDayType.isNullOrBlank() ->
            "$plannedDayType was planned for this day. No sets were recorded."
        wasPlanned -> "No sets were recorded on $formattedDate."
        else -> "This is a rest day in your $rotationDays-day rotation."
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyStateCompact(
                title = if (wasPlanned) "Nothing logged" else "Nothing planned",
                subtitle = subtitle,
                icon = if (wasPlanned) Lucide.CalendarX2 else Lucide.Moon,
                actionLabel = when {
                    isToday -> "Start workout"
                    wasPlanned -> "Log it now"
                    else -> "Add a workout"
                },
                onAction = onStart,
                modifier = Modifier.fillMaxWidth()
            )
            EmptyDayTextAction(text = "Copy from history", onClick = onCopyFromHistory)
            EmptyDayTextAction(text = "Import template", onClick = onImportFromProgram)
            if (!isToday) EmptyDayTextAction(text = "Jump to today", onClick = onGoToToday)
        }
    }
}

@Composable
private fun EmptyDayTextAction(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.height(SecondaryActionHeight),
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight(650)
        )
    }
}


@Composable
fun RotationVolumeBar(muscleVolumes: ImmutableList<MuscleVolume>) {
    if (muscleVolumes.isEmpty()) return

    val scrollState = rememberScrollState()
    val container = MaterialTheme.colorScheme.surfaceContainer
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()

    Surface(
        color = container,
        shape = RoundedCornerShape(20.dp),
        border = if (dark) null else BorderStroke(1.dp, CardHairline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's muscles · this rotation",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.padding(start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open cockpit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val count = muscleVolumes.size
                val spacing = 12.dp
                val innerPadding = 12.dp
                val available = maxWidth - (innerPadding * 2)
                val minItemWidth = 96.dp * LocalDensity.current.fontScale
                val fitsWithoutScroll = (count * minItemWidth + (count - 1) * spacing) <= available
                val itemWidth = if (fitsWithoutScroll) {
                    (available - (count - 1) * spacing) / count.toFloat()
                } else {
                    minItemWidth
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollAwareFadeEdges(
                            container,
                            scrollState.canScrollBackward,
                            scrollState.canScrollForward,
                            fadeWidth = 12.dp
                        )
                        .horizontalScroll(scrollState)
                        .padding(horizontal = innerPadding),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    muscleVolumes.forEach { vol ->
                        val target = vol.weeklyTarget
                        val done = vol.hardSetsDone
                        val progress = if (target > 0) done.toFloat() / target else 0f
                        Column(
                            modifier = Modifier.width(itemWidth),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = vol.muscleGroup.displayName(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight(650),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (target > 0) "$done/$target" else "$done",
                                    style = IronLogDataLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                if (target > 0 && done >= target) {
                                    Icon(
                                        imageVector = Lucide.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(12.dp)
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

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TemplatePickerBottomSheet(
    programsWithDays: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>>,
    onDismiss: () -> Unit,
    onSelect: (WorkoutDayTemplate) -> Unit,
    targetDate: LocalDate? = null
) {
    val haptic = LocalHapticFeedback.current
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.CalendarPlus,
                closeContentDescription = "Close template picker",
                subtitle = targetDate?.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
            ) {
                Text("Import template")
            }
        }
    ) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = listState.canScrollBackward,
                    canScrollDown = listState.canScrollForward
                )
        ) {
            programsWithDays.forEach { (program, days) ->
                if (days.isEmpty()) return@forEach
                item(key = "program-${program.id}") {
                    IronLogSheetSection(title = program.name) {
                        days.forEach { day ->
                            Surface(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onSelect(day)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .padding(vertical = 2.dp)
                                    .semantics { contentDescription = "Import ${day.name} from ${program.name}" },
                                shape = MaterialTheme.shapes.medium,
                                color = Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = day.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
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
