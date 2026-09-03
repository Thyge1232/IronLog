package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.BorderStroke
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.components.muscleShortCode
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.DataFontFamily
import androidx.compose.ui.semantics.contentDescription
// LX20: var `...ui.screens.training.program.create.scrollAwareFadeEdges`. Der findes TO
// implementationer af denne modifier — en screen-lokal i ProgramBuilderScreen.kt (default 0.08)
// og den i ui/components/FadeEdges.kt (default 0.14), hvis egen kommentar siger at den blev
// "promoveret hertil ... så builder + library deler én implementation". Den promovering blev
// aldrig gjort færdig: den gamle kopi blev ikke slettet, og fire kaldsteder peger stadig på den.
// Denne skærm flyttes til den delte. Adfærden er uændret, fordi kaldet nedenfor sætter en
// absolut bredde og dermed ikke rører nogen af de to fraktioner.
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.volumeRampColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    // LX27 (Q2): one noun. This read "No workout planned" on today and "No session planned" on
    // any other day — a deliberate branch, but the two words mean the same thing in this app, so
    // the difference signalled something it did not carry. "Workout" is the word everything else
    // uses: Finish Workout, Delete Workout, Start Next Workout, Plan Workout.
    //
    // The today/past branch itself stays, because it drives a genuinely different primary action
    // and a different subtitle. Only the noun is unified.
    val title = "Rest Day"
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


/**
 * Hard sets per muscle over the ROTATION containing the day on screen — not its calendar week.
 * Renamed from WeeklyVolumeBar: a Monday–Sunday window resets at a boundary an 8-day program
 * does not have, and the bar swung ±20% on identical training as the cycle drifted against the
 * week. Targets are scaled onto the rotation, so these numbers match the analytics heatmap.
 */
@Composable
fun RotationVolumeBar(viewModel: WorkoutSessionViewModel) {
    val muscleVolumes by viewModel.muscleVolumes.collectAsStateWithLifecycle()
    if (muscleVolumes.isEmpty()) return

    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        val count = muscleVolumes.size
        val spacing = 8.dp
        val innerPadding = ScreenPadding
        val available = maxWidth - (innerPadding * 2)
        // LX16: the label is "CODE done/target" and the item was a flat 64.dp, so the label
        // grew with the type scale while its box did not. At font_scale 1.30 the strip read
        // "BCK 9…  QUA 4…" — the target, which is half of what the strip is for, ellipsised
        // away first.
        //
        // 72.dp, not the old 64: "BCK 9/14" measures 59.3dp at 1.0x, leaving under 5dp of
        // slack, and the day back volume reaches double digits "BCK 12/14" is a character
        // wider (≈66.7dp) and clips with no font change at all. ×fontScale then carries it
        // up the type scale. Same remedy as AX21 on the analytics screen.
        val minItemWidth = 72.dp * LocalDensity.current.fontScale

        val fitsWithoutScroll = count > 0 &&
                (count * minItemWidth + (count - 1) * spacing) <= available
        val itemWidth = if (fitsWithoutScroll) {
            (available - (count - 1) * spacing) / count.toFloat()
        } else {
            minItemWidth
        }
        // #8-fade: fade styres af FAKTISK scroll-state, ikke af fitsWithoutScroll-estimatet.
        // Estimatet (minItemWidth=64dp) kan undervurdere den renderede label-bredde, så en
        // række der reelt overflows tidligere fik fitsWithoutScroll=true → hverken scroll
        // eller fade → hårdt klippet "QU|". Ved at koble fade til canScrollForward/Backward
        // får vi både scrollbarhed og en synlig fade-kant ved overflow, og INGEN falsk fade
        // over et fuldt synligt item når der ikke er overflow (canScroll*=false slukker den).
        //
        // LX20: kant-bredden angives nu ABSOLUT. Regnestykket ovenfor var rigtigt om fraktionen
        // (0.08·393dp ≈ 31dp) og forkert om konklusionen. "≥ én item-bredde fra kanten" gælder
        // ikke det YDERSTE item, og det er også data: labelen er "CODE done/target", den står
        // venstrestillet i sine 72dp, og de sidste 31dp af den er netop tallene. Målt på enheden
        // faldt "4/7" fra 3,00:1 til 1,47:1 i lyst tema og 4,28:1 til 1,71:1 i mørkt.
        //
        // 12dp er den bredeste kant der ikke kan nå ind i en label: "BCK 11/14" måler ca. 55dp
        // i et item på mindst 72dp, så der er ~17dp tom plads i højre side selv når itemet
        // ligger flush mod kanten. Det er stadig en synlig blødgøring — den eneste markering af
        // at striben kan scrolles — men den dækker ikke længere tal.
        val canScrollLeft = scrollState.canScrollBackward
        val canScrollRight = scrollState.canScrollForward
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .scrollAwareFadeEdges(
                    MaterialTheme.colorScheme.surface,
                    canScrollLeft,
                    canScrollRight,
                    fadeWidth = 12.dp
                )
                .horizontalScroll(scrollState)
                .padding(horizontal = innerPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            muscleVolumes.forEach { vol ->
                val target = vol.weeklyTarget
                val done = vol.hardSetsDone
                val progress = if (target > 0) done.toFloat() / target else 0f

                // Shared with the builder's volume bar, which had an identical copy. See
                // volumeRampColor for why this is a ramp and not a SignalRole.
                val color = volumeRampColor(progress)

                val code = muscleShortCode(vol.muscleGroup)
                val label = if (target > 0) "$code $done/$target" else code
                Column(
                    modifier = Modifier.width(itemWidth),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),  // 12sp mono
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TemplatePickerBottomSheet(
    programsWithDays: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>>,
    onDismiss: () -> Unit,
    onSelect: (WorkoutDayTemplate) -> Unit,
    targetDate: LocalDate? = null
) {
    val haptic = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        // S1: header and destination date sit OUTSIDE the scrolling list, and the programme name
        // is a sticky header. They were all inside one `verticalScroll`, so scrolling to the
        // fourth programme left "Day B"/"Day C" on screen with nothing saying which programme they
        // belonged to — and day names are not unique across programmes ("Push" and "Legs" each
        // appear under three). Picking wrong writes a whole training day onto a date.
        // CopyHistoryBottomSheet already solved this with stickyHeader; this matches it.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .navigationBarsPadding()
        ) {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close template picker"
            ) {
                Text(
                    text = "IMPORT TEMPLATE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }
            if (targetDate != null) {
                Text(
                    text = targetDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
            } else {
                Spacer(Modifier.height(16.dp))
            }
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = MaterialTheme.colorScheme.surface,
                        canScrollUp = listState.canScrollBackward,
                        canScrollDown = listState.canScrollForward
                    )
            ) {
                programsWithDays.forEach { (program, days) ->
                    if (days.isEmpty()) return@forEach
                    stickyHeader(key = "program-${program.id}") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = program.name.uppercase(Locale.ENGLISH),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextBlue,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .semantics { heading() }
                            )
                        }
                    }
                    items(days, key = { "day-${it.id}" }) { day ->
                        Surface(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onSelect(day)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 3.dp)
                                .semantics { contentDescription = "Import ${day.name} from ${program.name}" },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    item {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}
