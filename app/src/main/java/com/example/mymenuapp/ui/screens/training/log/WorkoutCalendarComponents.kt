package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarArrowUp
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.CalendarPlus
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.ListPlus
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesHorizontal
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.volume.DELOAD_NOT_COUNTED
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.ControlOutline
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.IronLogDataLabel
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SpacingLarge
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val PAGER_PAGE_COUNT = 2000
const val PAGER_CENTER = 1000
private val TEMPLATE_PICKER_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)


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
    onCreateProgram: () -> Unit = {},
    nextUpPreview: NextUpPreview? = null,
    isRestDay: Boolean = false
) {
    val wasPlanned = !isToday && !isFuture
    val resolvedNextUpName = nextUpPreview?.dayName ?: nextUpDayName
    val resolvedRotationDays = nextUpPreview?.rotationDays ?: rotationDays
    val showNextUpCard = isToday && !isRestDay && hasProgram && resolvedNextUpName != null
    val showRestDayShortcut = isToday && isRestDay && hasProgram && resolvedNextUpName != null
    // LOGIC-009: "Next up" er næste dag i sekvensen, ikke en hviledag; en fremtidig dag er ulogget.
    val subtitle = when {
        wasPlanned && !plannedDayType.isNullOrBlank() -> "$plannedDayType planned · no sets logged"
        wasPlanned -> "No sets logged"
        showNextUpCard -> "$resolvedRotationDays-day rotation"
        isToday -> "Rest day · $resolvedRotationDays-day rotation"
        else -> null
    }

    // DS-009: indholdet er top-forankret, så CTA'en ikke flytter sig mellem dage.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = EmptyStatePadding, bottom = SpacingLarge),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            !hasProgram -> EmptyStateCompact(
                title = "No workout yet",
                icon = Lucide.CalendarPlus,
                actionLabel = "Pick a program",
                onAction = onCreateProgram,
                modifier = Modifier.fillMaxWidth(),
                primaryAction = true
            )

            showNextUpCard -> {
                NextUpPreviewCard(
                    dayName = resolvedNextUpName!!,
                    rotationDays = resolvedRotationDays,
                    preview = nextUpPreview,
                    onStartNextUp = onStartNextUp
                )
                Spacer(Modifier.height(12.dp))
            }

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
        if (!hasProgram || showNextUpCard) {
            EmptyDayTextAction(
                text = if (wasPlanned) "Log it now" else "Start empty workout",
                icon = Lucide.Plus,
                onClick = onStart
            )
        }
        if (showRestDayShortcut) {
            EmptyDayTextAction(
                text = "Next up: $resolvedNextUpName",
                icon = Lucide.Dumbbell,
                onClick = onStartNextUp
            )
        }
        if (hasWorkoutHistory) {
            EmptyDayTextAction(
                text = "Copy from history",
                icon = Lucide.Copy,
                onClick = onCopyFromHistory
            )
        }
        if (hasProgram) {
            EmptyDayTextAction(
                text = "Import template",
                icon = Lucide.ListPlus,
                onClick = onImportFromProgram
            )
        }
        if (!isToday) {
            EmptyDayTextAction(
                text = "Jump to today",
                icon = Lucide.CalendarCheck,
                onClick = onGoToToday
            )
        }
    }
}

@Composable
private fun NextUpPreviewCard(
    dayName: String,
    rotationDays: Int,
    preview: NextUpPreview?,
    onStartNextUp: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding),
        shape = CardShape,
        border = CardDefaultBorder,
        shadowElevation = CardShadowElevation,
        color = CardContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Dumbbell,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Next up: $dayName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$rotationDays-day rotation",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (preview != null && preview.targetMuscles.isNotEmpty()) {
                Text(
                    text = preview.targetMuscles.joinToString(" · ") { it.displayName() },
                    style = IronLogDataLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (preview != null && preview.exercises.isNotEmpty()) {
                HorizontalDivider(color = CardHairline)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    preview.exercises.forEach { exercise ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${exercise.targetSets} × ${exercise.targetReps}",
                                style = IronLogDataLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            IronLogPrimaryButton(
                text = "Start $dayName",
                icon = Lucide.Dumbbell,
                onClick = onStartNextUp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** UX-12 del 2: banner med luft og direkte Finish-handling; Discard bor stadig i topmenuen. */
@Composable
fun PartialDayBanner(
    loggedSets: Int,
    totalSets: Int,
    onFinishWorkout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = partialDayStatus(loggedSets, totalSets),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        IronLogSecondaryButton(
            text = "Finish",
            onClick = onFinishWorkout
        )
    }
}

internal fun partialDayStatus(loggedSets: Int, totalSets: Int): String =
    "Unfinished · $loggedSets/$totalSets sets"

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


/** Én horisontalt scrollende linje med blød fade-kant; opfyldte mål i tertiary (#144.6). */
@Composable
fun RotationVolumeBar(muscleVolumes: ImmutableList<MuscleVolume>, isDeloadWeek: Boolean = false) {
    if (muscleVolumes.isEmpty()) return
    val scrollState = rememberScrollState()
    val fadeColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .scrollAwareFadeEdgesHorizontal(
                    color = fadeColor,
                    canScrollStart = { scrollState.canScrollBackward },
                    canScrollEnd = { scrollState.canScrollForward },
                    fadeWidth = 24.dp
                )
                .horizontalScroll(scrollState)
                .padding(start = ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            muscleVolumes.forEach { volume ->
                val isGoalMet = volume.weeklyTarget > 0 && volume.hardSetsDone >= volume.weeklyTarget
                val chipContainer = if (isGoalMet) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                val chipContent = if (isGoalMet) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = InputShape,
                    color = chipContainer,
                    border = BorderStroke(1.dp, ControlOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isGoalMet) {
                            Icon(
                                imageVector = Lucide.Check,
                                contentDescription = null,
                                tint = chipContent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = rotationVolumeItemText(volume),
                            style = IronLogDataLabel,
                            color = chipContent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        // LOGIC-004/#76: deload tæller 0 hårde sæt; cockpittet forklarer det, Todays bar skal også.
        rotationVolumeNote(isDeloadWeek)?.let { note ->
            Text(
                text = note,
                modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 4.dp),
                style = IronLogDataLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun rotationVolumeNote(isDeloadWeek: Boolean): String? =
    if (isDeloadWeek) DELOAD_NOT_COUNTED else null

internal fun rotationVolumeItemText(volume: MuscleVolume): String {
    val name = volume.muscleGroup.displayName()
    return if (volume.weeklyTarget > 0) "$name ${volume.hardSetsDone}/${volume.weeklyTarget}"
    else "$name ${volume.hardSetsDone}"
}

internal fun rotationVolumeLine(muscleVolumes: List<MuscleVolume>): String =
    muscleVolumes.joinToString(" · ", transform = ::rotationVolumeItemText)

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

internal fun weekAdvanceButtonLabel(label: String): String {
    val trimmed = label.removePrefix("Advance to ").trim()
    val formatted = trimmed.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.ENGLISH) else ch.toString()
    }
    return "$formatted →"
}

@Composable
fun WeekAdvanceReminder(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp),
        shape = CardShape,
        border = CardDefaultBorder,
        shadowElevation = CardShadowElevation,
        color = CardContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Lucide.CalendarArrowUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Week complete",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IronLogSecondaryButton(
                text = weekAdvanceButtonLabel(label),
                onClick = onClick
            )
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
                subtitle = targetDate?.format(TEMPLATE_PICKER_DATE_FORMAT)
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
                    canScrollUp = { listState.canScrollBackward },
                    canScrollDown = { listState.canScrollForward }
                )
        ) {
            if (programsWithDays.values.all { it.isEmpty() }) {
                item(key = "no-templates") {
                    EmptyStateCompact(
                        title = "No templates yet",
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
                                        imageVector = Lucide.ListPlus,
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
