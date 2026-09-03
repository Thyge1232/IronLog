package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CopyHistoryBottomSheet(
    sessions: List<PlannedWorkout>,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    targetDate: LocalDate? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .navigationBarsPadding()
        ) {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close copy history"
            ) {
                Text(
                    text = "COPY WORKOUT",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
            }
            // S3: "Copy from" stood here and restated the title it sat under. The sibling sheet's
            // subtitle names the destination date, which is worth a line; this one named nothing.
            // The spacing it carried is kept, so nothing else moves.
            Spacer(Modifier.height(20.dp))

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
                val today = LocalDate.now()
                val sectioned = remember(sessions, today) {
                    groupSessionsByRecency(sessions, today)
                }

                // S2: the 400 dp cap is gone — the owner chose the full-height model that
                // Import from Templates already used, so the two sheets on this screen stop
                // answering the same gesture differently. Deliberately NO `weight(1f)`: the list
                // grows with its content up to the sheet's own bound, so two sessions give a short
                // sheet and twenty give a tall one. Forcing the remaining space would open a
                // half-empty sheet on a lifter with little history.
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.scrollAwareFadeEdgesVertical(
                        color = MaterialTheme.colorScheme.surface,
                        canScrollUp = listState.canScrollBackward,
                        canScrollDown = listState.canScrollForward
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    sectioned.forEach { (header, items) ->
                        stickyHeader(key = header) {
                            // S6: `tonalElevation` was set here and did nothing. M3 applies its
                            // tonal overlay only when the colour IS `surface`; with an explicit
                            // `surfaceVariant` it is ignored. Measured before removal: the band
                            // read #F3F4F6, which is SurfaceVariantLight unchanged.
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 8.dp
                                    )
                                )
                            }
                        }

                        items(items, key = { it.id }) { session ->
                            SessionRow(
                                session = session,
                                onClick = { onSelect(session.scheduledDate) },
                                targetDate = targetDate
                            )
                        }
                    }
                }
            }
        }
    }
}



/**
 * S5: this split used to live inside `remember(sessions)` with `LocalDate.now()` read in the
 * lambda, so it froze for the sheet's lifetime — open the sheet at 23:55 and use it at 00:05, and
 * yesterday's session still read "This Week". `today` is a parameter so the boundary can be
 * asserted in a test rather than by waiting for a calendar day to pass.
 *
 * Week starts Monday, matching the rest of the app's rotation maths.
 */
internal fun groupSessionsByRecency(
    sessions: List<PlannedWorkout>,
    today: LocalDate
): List<Pair<String, List<PlannedWorkout>>> {
    val thisWeekStart = today.with(DayOfWeek.MONDAY)
    val lastWeekStart = thisWeekStart.minusWeeks(1)
    return sessions.groupBy { session ->
        when {
            session.scheduledDate >= thisWeekStart -> "This Week"
            session.scheduledDate >= lastWeekStart -> "Last Week"
            else -> "Older"
        }
    }.entries.map { it.key to it.value }
}

@Composable
private fun SessionRow(
    session: PlannedWorkout,
    onClick: () -> Unit,
    targetDate: LocalDate? = null
) {
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            isExpanded = !isExpanded
        },
        shape = MaterialTheme.shapes.medium,
        color = if (isExpanded) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                // #5-rest: row-as-target. Root Surface(onClick={isExpanded=!isExpanded}) gør hele
                // rækken tappable med ripple over fuld bredde; ≥56dp sikres her. Den indre COPY-knap
                // sidder i AnimatedVisibility-området og fanger selv sit tap (indre clickable vinder),
                // så den kollapser ikke rækken når man kopierer.
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.scheduledDate.format(
                            DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
                        ),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Medium
                    )
                    if (session.scheduledDate.year != LocalDate.now().year) {
                        Text(
                            text = session.scheduledDate.year.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tagLabel = session.dayType?.uppercase(Locale.ENGLISH) ?: "CUSTOM"
                    val tagBg = if (session.dayType != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    val tagTextColor = if (session.dayType != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                    Surface(
                        shape = IronLogCompactShape,
                        color = tagBg
                    ) {
                        Text(
                            text = tagLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tagTextColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    // This one carried no height at all and rendered at Material's ~40dp,
                    // below the 48dp floor the rest of the app targets.
                    IronLogPrimaryButton(
                        text = targetDate?.let {
                            "Copy to ${it.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))}"
                        } ?: "Copy This Workout",
                        onClick = onClick,
                        icon = Icons.Default.ContentCopy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
