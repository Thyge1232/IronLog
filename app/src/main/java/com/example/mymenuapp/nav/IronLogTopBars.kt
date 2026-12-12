package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.SettingsTopBarAction
import com.example.mymenuapp.ui.components.formatPeriodizationTag
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class LiveSessionStatus(
    val loggedSets: Int,
    val totalSets: Int,
    val sessionStartTimeMs: Long = 0L
)

/** UX-26: kompakt live pas-status ("42 min · 9/14 sets" eller "0/14 sets" før første sæt). */
internal fun formatLiveSessionStatus(
    loggedSets: Int,
    totalSets: Int,
    elapsedMinutes: Int?
): String? {
    if (totalSets <= 0) return null
    val setsText = "$loggedSets/$totalSets sets"
    return if (elapsedMinutes != null && elapsedMinutes >= 0) {
        "$elapsedMinutes min · $setsText"
    } else {
        setsText
    }
}

/** LOGIC-008/DS-001: Today-fanens hoved. Titlen er fanens navn, ikke programmet. */
internal data class LogTopBarHeader(val title: String, val subtitle: String?)

internal const val LogTopBarTitle = "Today"
internal const val EditFinishedSessionTitle = "Edit finished session?"
internal const val EditFinishedSessionBody =
    "You can correct weights, reps and RPE, and un-log or delete sets. " +
        "Volume, PR history and next-session targets update when you finish editing."
private const val EditingTopBarTag = "Editing"
private val TOP_BAR_DATE_FORMATTER = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** LOGIC-008: blok/uge gælder kun i dag; et pas fra en anden dag viser sin egen dato og dagtype. */
internal fun logTopBarHeader(
    isToday: Boolean,
    periodization: ProgramPeriodization?,
    date: LocalDate?,
    dayType: String?,
    isEditingCompletedSession: Boolean
): LogTopBarHeader {
    val editing = EditingTopBarTag.takeIf { isEditingCompletedSession }
    val parts = if (isToday) {
        listOfNotNull(
            periodization?.programName,
            periodization?.let { formatPeriodizationTag(it.blockType.displayName, it.weekInBlock) },
            editing
        )
    } else {
        listOfNotNull(
            date?.format(TOP_BAR_DATE_FORMATTER),
            dayType?.takeIf { it.isNotBlank() },
            editing
        )
    }
    return LogTopBarHeader(LogTopBarTitle, parts.joinToString(" · ").takeIf { it.isNotEmpty() })
}

/** UX-010: a finished session is deleted; an unfinished day is discarded. */
internal enum class WorkoutDestructiveAction { Delete, Discard }

internal val WorkoutDestructiveAction.menuLabel: String
    get() = if (this == WorkoutDestructiveAction.Discard) "Discard workout" else "Delete workout"

internal fun workoutDestructiveAction(state: ScaffoldUiState): WorkoutDestructiveAction? = when {
    state.isEditingCompletedSession && state.canDeleteWorkout -> WorkoutDestructiveAction.Delete
    state.hasActiveWorkout && !state.isSessionFinished -> WorkoutDestructiveAction.Discard
    state.canDeleteWorkout -> WorkoutDestructiveAction.Delete
    else -> null
}

@Composable
internal fun WorkoutLogTopBar(
    title: String,
    subtitle: String?,
    state: ScaffoldUiState,
    canFinish: Boolean,
    timerSecondsRemaining: Int? = null,
    onSettingsClick: () -> Unit,
    onFinishClick: () -> Unit,
    onEditTargetsClick: () -> Unit,
    onEditSetsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    timerPill: (@Composable () -> Unit)? = null,
    isTimerPillVisible: Boolean = false,
    liveSessionStatus: LiveSessionStatus? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val collapseSettingsIntoMenu = shouldCollapseTopBarSettings(
        isEditingCompletedSession = state.isEditingCompletedSession,
        hasTimerPill = isTimerPillVisible || timerSecondsRemaining != null,
        fontScale = LocalDensity.current.fontScale
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CompactIndustrialTopBar(
                title = title,
                subtitle = subtitle,
                // DS-001/DESIGN.md:324: Today er en rodfane og bærer derfor 32 sp-titlen, ikke underskærmens 18 sp.
                titleStyle = MaterialTheme.typography.displayMedium,
                actions = {
                    if (state.isEditingCompletedSession) {
                        IronLogPrimaryButton(
                            text = "Done",
                            onClick = onEditSetsClick,
                            height = SecondaryActionHeight,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        )
                    }
                    if (timerPill != null) {
                        timerPill()
                    } else if (timerSecondsRemaining != null) {
                        TimerPillBadge(timerSecondsRemaining)
                    }
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IronLogOverflowMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (state.hasActiveWorkout && canFinish) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Finish workout",
                                            fontWeight = FontWeight(650),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onFinishClick()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Weekly muscle targets") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Tune,
                                        null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onEditTargetsClick()
                                }
                            )
                            // R4/PSM-12: Edit sets vises når sessionen kan redigeres.
                            if (state.canEditSets) {
                                DropdownMenuItem(
                                    text = {
                                        Text(if (state.isEditingCompletedSession) "Done editing" else "Edit sets")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (state.isEditingCompletedSession) Lucide.Check else Lucide.Pencil,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onEditSetsClick()
                                    }
                                )
                            }
                            if (collapseSettingsIntoMenu) {
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Settings,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onSettingsClick()
                                    }
                                )
                            }
                            // UX-010: deletion needs a deliberate unlock via Edit sets; an unfinished day
                            // shares the slot for discarding the session it already logged.
                            val destructiveAction = workoutDestructiveAction(state)
                            if (destructiveAction != null) {
                                if (collapseSettingsIntoMenu) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            destructiveAction.menuLabel,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Trash2,
                                            null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onDeleteClick()
                                    }
                                )
                            }
                        }
                    }
                    if (!collapseSettingsIntoMenu) {
                        SettingsTopBarAction(onClick = onSettingsClick)
                    }
                }
            )
            if (liveSessionStatus != null && state.hasActiveWorkout && !state.isSessionFinished) {
                LiveSessionStatusLine(status = liveSessionStatus)
            }
        }
    }
}

@Composable
private fun LiveSessionStatusLine(
    status: LiveSessionStatus,
    nowMillisProvider: () -> Long = System::currentTimeMillis
) {
    var nowMs by remember(status.sessionStartTimeMs) { mutableLongStateOf(nowMillisProvider()) }
    LaunchedEffect(status.sessionStartTimeMs) {
        if (status.sessionStartTimeMs <= 0L) return@LaunchedEffect
        while (true) {
            nowMs = nowMillisProvider()
            delay(15_000L)
        }
    }
    val elapsedMinutes = if (status.sessionStartTimeMs > 0L) {
        ((nowMs - status.sessionStartTimeMs) / 60_000L).toInt().coerceAtLeast(0)
    } else {
        null
    }
    val label = formatLiveSessionStatus(status.loggedSets, status.totalSets, elapsedMinutes) ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

/** Flyt Settings ind i ⋮-menuen når Done, hviletimer-pille eller stor skrift kolliderer med ⋮ + ⚙ (UX-25). */
internal fun shouldCollapseTopBarSettings(
    isEditingCompletedSession: Boolean,
    hasTimerPill: Boolean,
    fontScale: Float
): Boolean = isEditingCompletedSession || hasTimerPill || fontScale >= 1.3f
