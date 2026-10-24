package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CalendarPlus
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.muscleShortCode
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.volumeRampColor
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.ui.semantics.contentDescription
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons

const val PAGER_PAGE_COUNT = 2000
const val PAGER_CENTER = 1000





// Tilføj import hvis manglende: import androidx.compose.material.icons.filled.Today
@Composable
fun NoWorkoutContent(
    date: LocalDate,
    isToday: Boolean,
    programName: String? = null,
    onStart: () -> Unit,
    onImportFromProgram: () -> Unit,
    onCopyFromHistory: () -> Unit,
    onGoToToday: () -> Unit
) {
    val formatter = remember(date) { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH) }
    val title = "Rest day"
    val formattedDate = date.format(formatter)
    val subtitle = if (!programName.isNullOrBlank()) "$programName · $formattedDate"
    else formattedDate

    EmptyStateLayout(
        title = title,
        subtitle = subtitle,
        primaryButtonText = if (isToday) "Start Workout" else "Plan Workout",
        onPrimaryClick = onStart,
        secondaryButton1Text = "Copy from History",
        onSecondary1Click = onCopyFromHistory,
        secondaryButton2Text = "Import Template",
        onSecondary2Click = onImportFromProgram,
        secondaryButton3Text = if (!isToday) "Jump to Today" else null,
        secondaryButton3Icon = Icons.Default.Today,
        onSecondary3Click = if (!isToday) onGoToToday else null
    )
}


@Composable
fun RotationVolumeBar(
    viewModel: WorkoutSessionViewModel,
    rotationDays: Int = 7
) {
    val muscleVolumes by viewModel.muscleVolumes.collectAsStateWithLifecycle()
    if (muscleVolumes.isEmpty()) return

    val scheme = MaterialTheme.colorScheme
    val trackColor = scheme.surfaceContainerHighest
    val planFillColor = TextBlue
    val doneColor = scheme.primary
    val mutedText = scheme.onSurfaceVariant

    Surface(
        color = scheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp)
            .padding(bottom = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly sets · after today's plan",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = mutedText
                )
                Text(
                    text = "Rotation $rotationDays days",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = mutedText
                )
            }

            // Muscle items row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                muscleVolumes.forEach { vol ->
                    val target = vol.weeklyTarget
                    val done = vol.hardSetsDone
                    val doneProgress = if (target > 0) done.toFloat() / target else 0f
                    val planProgress = if (target > 0) (target - done).coerceAtLeast(0).toFloat() / target else 0f

                    val code = muscleShortCode(vol.muscleGroup)
                    // Format: "done→target/total" e.g. "9→15/24"
                    val label = if (target > 0) "$code $done→$target/$target" else code

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Name + label row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = vol.muscleGroup.displayName(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                ),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = DataFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                ),
                                fontWeight = FontWeight.Normal,
                                color = mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Dual-progress bar: done (primary) + plan (planFill) + remaining (track)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        ) {
                            // Done portion
                            Box(
                                modifier = Modifier
                                    .weight(doneProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(doneColor, RoundedCornerShape(3.dp))
                            )
                            // Plan portion
                            Box(
                                modifier = Modifier
                                    .weight(planProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(planFillColor, RoundedCornerShape(3.dp))
                            )
                            // Remaining track
                            Box(
                                modifier = Modifier
                                    .weight((1f - doneProgress - planProgress).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(trackColor, RoundedCornerShape(3.dp))
                            )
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
