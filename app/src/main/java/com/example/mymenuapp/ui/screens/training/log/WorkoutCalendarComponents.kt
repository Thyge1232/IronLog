package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarPlus
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.volume.DELOAD_NOT_COUNTED
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.IronLogDataLabel
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TextBlue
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
    onGoToToday: () -> Unit,
    hasProgram: Boolean = true,
    /** False on a fresh log: there is nothing to copy, so the action would open an empty picker. */
    hasWorkoutHistory: Boolean = true,
    nextUpDayName: String? = null,
    onStartNextUp: () -> Unit = {},
    onCreateProgram: () -> Unit = {}
) {
    val formattedDate = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
    }
    val wasPlanned = !isToday && !isFuture
    val nextUp = nextUpDayName?.takeIf { isToday && hasProgram }
    // LOGIC-009: "Next up" er næste dag i sekvensen, ikke en hviledag; en fremtidig dag er ulogget.
    val subtitle = when {
        wasPlanned && !plannedDayType.isNullOrBlank() ->
            "$plannedDayType was planned for this day. No sets were recorded."
        wasPlanned -> "No sets were recorded on $formattedDate."
        nextUp != null -> "Next in your $rotationDays-day rotation."
        isToday -> "This is a rest day in your $rotationDays-day rotation."
        else -> null
    }

    // DS-009: indholdet er top-forankret, så CTA'en ikke flytter sig mellem dage.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = EmptyStatePadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            !hasProgram -> EmptyStateCompact(
                title = "No workout yet",
                subtitle = "Pick a program to plan your days, or log a workout by hand.",
                icon = Lucide.CalendarPlus,
                actionLabel = "Pick a program",
                onAction = onCreateProgram,
                modifier = Modifier.fillMaxWidth()
            )

            nextUp != null -> EmptyStateCompact(
                title = "Next up: $nextUp",
                subtitle = subtitle,
                icon = Lucide.Dumbbell,
                actionLabel = "Start $nextUp",
                onAction = onStartNextUp,
                modifier = Modifier.fillMaxWidth()
            )

            else -> EmptyStateCompact(
                title = when {
                    wasPlanned -> "Nothing logged"
                    isFuture -> "Nothing logged yet"
                    else -> "Nothing planned"
                },
                subtitle = subtitle,
                icon = when {
                    wasPlanned -> Lucide.CalendarX2
                    isFuture -> Lucide.CalendarPlus
                    else -> Lucide.Moon
                },
                actionLabel = when {
                    isToday -> "Start workout"
                    wasPlanned -> "Log it now"
                    else -> "Add a workout"
                },
                onAction = onStart,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!hasProgram || nextUp != null) {
            EmptyDayTextAction(
                text = if (wasPlanned) "Log it now" else "Start empty workout",
                icon = Icons.Default.Add,
                onClick = onStart
            )
        }
        if (hasWorkoutHistory) {
            EmptyDayTextAction(
                text = "Copy from history",
                icon = Icons.Default.ContentCopy,
                onClick = onCopyFromHistory
            )
        }
        if (hasProgram) {
            EmptyDayTextAction(
                text = "Import template",
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                onClick = onImportFromProgram
            )
        }
        if (!isToday) {
            EmptyDayTextAction(
                text = "Jump to today",
                icon = Icons.Default.Today,
                onClick = onGoToToday
            )
        }
    }
}

/** UX-010: banneret er ren status; afslut-baren er skærmens eneste Finish. */
@Composable
fun PartialDayBanner(loggedSets: Int, totalSets: Int, onDiscard: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = partialDayStatus(loggedSets, totalSets),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        EmptyDayTextAction(
            text = "Discard",
            onClick = onDiscard,
            contentColor = MaterialTheme.colorScheme.error
        )
    }
}

internal fun partialDayStatus(loggedSets: Int, totalSets: Int): String =
    "Never finished · $loggedSets of $totalSets sets logged"

/** UX-031/DS-009: én tekstknap med ikon for tom-tilstandens handlinger, delt af dag og pas. */
@Composable
internal fun EmptyDayTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = SecondaryActionHeight),
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = contentColor
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight(650)
        )
    }
}


/** Én linje, fx "Chest 2/8 · Triceps 4/4" (#92e); ingen kort, ingen bjælker. */
@Composable
fun RotationVolumeBar(muscleVolumes: ImmutableList<MuscleVolume>, isDeloadWeek: Boolean = false) {
    if (muscleVolumes.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp)
    ) {
        Text(
            text = rotationVolumeLine(muscleVolumes),
            style = IronLogDataLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // LOGIC-004/#76: deload tæller 0 hårde sæt; cockpittet forklarer det, Todays bar skal også.
        rotationVolumeNote(isDeloadWeek)?.let { note ->
            Text(
                text = note,
                modifier = Modifier.padding(top = 4.dp),
                style = IronLogDataLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun rotationVolumeNote(isDeloadWeek: Boolean): String? =
    if (isDeloadWeek) DELOAD_NOT_COUNTED else null

/** UX-001: påmindelsen vises, mens ugen er fuldført; den skjules når programmets ugetæller er rykket videre. */
internal fun shouldOfferWeekAdvance(sessionsDone: Int, sessionsTotal: Int): Boolean =
    sessionsTotal > 0 && sessionsDone >= sessionsTotal

// UX-001: weekWhenCompleted fanges ved fuldførelsen; når programmets ugetæller stiger ved en
// fremrykning, skjules påmindelsen i stedet for at gentages i den nye uge.
internal fun weekAdvanceReminderVisible(
    weekComplete: Boolean,
    programWeek: Int?,
    weekWhenCompleted: Int?
): Boolean = weekComplete && (weekWhenCompleted == null || weekWhenCompleted == programWeek)

@Composable
fun WeekAdvanceReminder(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Week complete",
            style = IronLogDataLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onClick,
            modifier = Modifier.heightIn(min = SecondaryActionHeight),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight(650),
                color = TextBlue
            )
        }
    }
}

internal fun rotationVolumeLine(muscleVolumes: List<MuscleVolume>): String =
    muscleVolumes.joinToString(" · ") { volume ->
        val name = volume.muscleGroup.displayName()
        if (volume.weeklyTarget > 0) "$name ${volume.hardSetsDone}/${volume.weeklyTarget}"
        else "$name ${volume.hardSetsDone}"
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
            if (programsWithDays.values.all { it.isEmpty() }) {
                item(key = "no-templates") {
                    EmptyStateCompact(
                        title = "No templates yet",
                        subtitle = "Create a program with training days to import them here.",
                        icon = Lucide.CalendarX2
                    )
                }
            }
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
                                        fontWeight = FontWeight(650),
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
