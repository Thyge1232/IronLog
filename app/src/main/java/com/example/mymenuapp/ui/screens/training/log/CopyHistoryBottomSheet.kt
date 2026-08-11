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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.theme.SheetPadding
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
        // LX20: the one sheet on the log screen that never set this, so it rendered on M3's
        // own baseline — measured #F7F2FA on the phone, a lavender tint beside four white
        // sheets. Same root cause as the dialog finding in ui-audit-2.md (no
        // surfaceContainer* tokens in the schemes); the theme-wide fix is its own change,
        // this line just puts the sheet in the app's palette.
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .navigationBarsPadding()
        ) {
            // N2: explicit, tappable close affordance. The scrim and the grab handle still
            // dismiss the sheet; this is the third way out, for a hand already on the screen.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Copy from History",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Copy from",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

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
                val sectioned = remember(sessions) {
                    val today = LocalDate.now()
                    val thisWeekStart = today.with(DayOfWeek.MONDAY)
                    val lastWeekStart = thisWeekStart.minusWeeks(1)

                    sessions.groupBy { session ->
                        when {
                            session.scheduledDate >= thisWeekStart -> "This Week"      // ✅ FIX 4
                            session.scheduledDate >= lastWeekStart -> "Last Week"      // ✅ FIX 4
                            else -> "Older"                                            // ✅ FIX 4
                        }
                    }.entries.toList()
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    sectioned.forEach { (header, items) ->
                        stickyHeader(key = header) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                tonalElevation = 1.dp,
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



@Composable
private fun SessionRow(
    session: PlannedWorkout,
    onClick: () -> Unit,
    targetDate: LocalDate? = null
) {
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = { isExpanded = !isExpanded },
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
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.scheduledDate.format(
                            DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    if (session.scheduledDate.year != LocalDate.now().year) {
                        Text(
                            text = session.scheduledDate.year.toString(),
                            style = MaterialTheme.typography.labelSmall,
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
                        shape = RoundedCornerShape(6.dp),
                        color = tagBg,
                        tonalElevation = 1.dp
                    ) {
                        Text(
                            text = tagLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tagTextColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                        onClick = onClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = targetDate?.let {
                                "COPY TO ${it.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)).uppercase(Locale.ENGLISH)}"
                            } ?: "COPY THIS WORKOUT",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
