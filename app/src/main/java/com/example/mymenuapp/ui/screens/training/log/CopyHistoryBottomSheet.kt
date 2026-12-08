package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.SessionStats
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val COPY_DATE_THIS_YEAR_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val COPY_DATE_OTHER_YEAR_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CopyHistoryBottomSheet(
    sessions: List<PlannedWorkout>,
    summaries: Map<Long, SessionStats>,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    targetDate: LocalDate? = null,
    today: LocalDate
) {
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close copy history"
            ) {
                Text(copySheetTitle(targetDate), modifier = Modifier.weight(1f))
            }
        }
    ) {
        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCompact(
                    title = "No completed workouts",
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

/** Rækken viser kun hvilke øvelser passet indeholdt; varighed og volumen står andre steder (#132 K-3). */
internal fun sessionMetaLabel(stats: SessionStats?): String? = exerciseNamesLabel(stats)
/** Up to three names say which session it was; older rows without names fall back to the count. */
private const val MAX_NAMED_EXERCISES = 3

private fun exerciseNamesLabel(stats: SessionStats?): String? {
    val count = stats?.exerciseCount ?: 0
    val names = stats?.exerciseNames.orEmpty().take(MAX_NAMED_EXERCISES)
    if (names.isEmpty()) {
        return count.takeIf { it > 0 }?.let { "$it ${if (it == 1) "exercise" else "exercises"}" }
    }
    val hidden = count - names.size
    val listed = names.joinToString(", ")
    return if (hidden > 0) "$listed +$hidden" else listed
}

/** The row has no expandable state, so the state TalkBack needs is what a tap will do. */
internal fun copyTargetLabel(targetDate: LocalDate?): String = targetDate?.let {
    "Copy to ${it.format(COPY_DATE_THIS_YEAR_FORMAT)}"
} ?: "Copy this workout"

internal fun copySheetTitle(targetDate: LocalDate?): String =
    targetDate?.let { copyTargetLabel(it) } ?: "Copy workout"

/** Årstallet står kun på datoen, så det kun vises når passet ikke er fra i år (#132 K-2). */
internal fun sessionDateLabel(date: LocalDate, today: LocalDate): String = date.format(
    if (date.year == today.year) COPY_DATE_THIS_YEAR_FORMAT else COPY_DATE_OTHER_YEAR_FORMAT
)

private val COPY_DATE_THIS_YEAR_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val COPY_DATE_OTHER_YEAR_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

@Composable
private fun SessionRow(
    session: PlannedWorkout,
    stats: SessionStats?,
    onClick: () -> Unit,
    targetDate: LocalDate? = null,
    today: LocalDate
) {
    val haptic = LocalHapticFeedback.current
    val meta = sessionMetaLabel(stats)
    val copyTarget = copyTargetLabel(targetDate)
    val dayType = session.dayType?.takeIf { it.isNotBlank() }
    val dateLabel = sessionDateLabel(session.scheduledDate, today)

    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = copyTarget }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dayType ?: dateLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta != null) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (dayType != null) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
