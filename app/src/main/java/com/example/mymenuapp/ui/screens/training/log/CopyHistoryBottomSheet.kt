package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.SessionStats
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.formatCount
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CopyHistoryBottomSheet(
    sessions: List<PlannedWorkout>,
    summaries: Map<Long, SessionStats>,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    targetDate: LocalDate? = null,
    today: LocalDate = LocalDate.now()
) {
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close copy history",
                subtitle = targetDate?.let {
                    "Pick a completed session to copy into " +
                        it.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
                } ?: "Pick a completed session to copy"
            ) {
                Text("Copy workout", modifier = Modifier.weight(1f))
            }
        }
    ) {
        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCompact(
                    title = "No completed workouts",
                    subtitle = "Finish a session first, then it can be copied here.",
                    icon = Icons.Default.History
                )
            }
        } else {
            val sectioned = remember(sessions, today) {
                groupSessionsByRecency(sessions, today)
            }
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
                sectioned.forEach { (header, groupSessions) ->
                    item(key = header) {
                        IronLogSheetSection(title = header) {
                            groupSessions.forEach { session ->
                                SessionRow(
                                    session = session,
                                    stats = summaries[session.id],
                                    onClick = { onSelect(session.scheduledDate) },
                                    targetDate = targetDate,
                                    today = today
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** S5: `today` er parameter, så ugegrænsen kan testes og ikke fryser i remember. Uge starter mandag. */
internal fun groupSessionsByRecency(
    sessions: List<PlannedWorkout>,
    today: LocalDate
): List<Pair<String, List<PlannedWorkout>>> {
    val thisWeekStart = today.with(DayOfWeek.MONDAY)
    val lastWeekStart = thisWeekStart.minusWeeks(1)
    return sessions.groupBy { session ->
        when {
            session.scheduledDate >= thisWeekStart -> "This week"
            session.scheduledDate >= lastWeekStart -> "Last week"
            else -> "Older"
        }
    }.entries.map { it.key to it.value }
}

/** Metadata for the expanded row; unknown values are omitted instead of rendered as zero. */
internal fun sessionMetaLabel(session: PlannedWorkout, stats: SessionStats?): String? {
    val exercises = stats?.exerciseCount?.takeIf { it > 0 }?.let {
        "$it ${if (it == 1) "exercise" else "exercises"}"
    }
    val duration = session.durationMinutes?.takeIf { it > 0 }?.let {
        if (it < 60) "$it min" else String.format(Locale.US, "%d:%02d h", it / 60, it % 60)
    }
    val volume = stats?.totalVolumeKg?.takeIf { it > 0.0 }?.let {
        "${formatCount(it.roundToInt())} kg"
    }
    return listOfNotNull(exercises, duration, volume).joinToString(" · ").ifBlank { null }
}

@Composable
private fun SessionRow(
    session: PlannedWorkout,
    stats: SessionStats?,
    onClick: () -> Unit,
    targetDate: LocalDate? = null,
    today: LocalDate = LocalDate.now()
) {
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            isExpanded = !isExpanded
        },
        shape = MaterialTheme.shapes.medium,
        color = if (isExpanded) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listOfNotNull(
                            session.scheduledDate.format(
                                DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
                            ),
                            session.dayType?.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (session.scheduledDate.year != today.year) {
                        Text(
                            text = session.scheduledDate.year.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    sessionMetaLabel(session, stats)?.let { meta ->
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    IronLogPrimaryButton(
                        text = targetDate?.let {
                            "Copy to ${it.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))}"
                        } ?: "Copy this workout",
                        onClick = onClick,
                        icon = Icons.Default.ContentCopy,
                        modifier = Modifier.fillMaxWidth(),
                        height = SecondaryActionHeight,
                        shape = PillShape
                    )
                }
            }
        }
    }
}
