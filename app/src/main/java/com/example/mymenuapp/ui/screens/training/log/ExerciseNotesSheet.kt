package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.TextBlue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.heading
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.TouchRole
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)
private val SESSION_RPE_HALF = listOf(6.5f, 7.5f, 8.5f, 9.5f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseNotesSheet(
    exerciseName: String,
    initialNotes: String,
    exerciseId: Long,
    onDismiss: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>>
) {
    var notesText by rememberSaveable { mutableStateOf(initialNotes) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var historicalNotes by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    // Single source of truth for "did the user change anything" — drives BOTH the
    // dismiss-guard and the Save-button enabled-state so they can never disagree
    // (a disabled Save with a firing guard, or vice versa, is a mapping trap).
    val trimmedCurrent = notesText.trim()
    val trimmedInitial = initialNotes.trim()
    val isDirty = trimmedCurrent != trimmedInitial
    val isEmpty = trimmedCurrent.isEmpty()
    val hadInitial = trimmedInitial.isNotEmpty()

    // Audit #2: Tom tekst lader skuffen lukke frit; ændret tekst fremhæver Save.
    val isClearMode = isEmpty && hadInitial
    val saveEnabled = !isEmpty && isDirty

    val requestDismiss: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    // LX22: Scrim-tap fanges så uslettede ændringer ikke tabes uden bekræftelse.
    val isDirtyNow by rememberUpdatedState(isDirty)
    val notesSheetState = rememberModalBottomSheetState(
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && isDirtyNow) {
                showDiscardDialog = true
                false
            } else true
        }
    )

    LaunchedEffect(exerciseId) {
        isLoadingHistory = true
        historicalNotes = onFetchHistoryNotes(exerciseId)
        isLoadingHistory = false
    }

    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard note?",
            body = "Your changes will be lost.",
            confirmLabel = "Discard",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "Keep Editing"
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = notesSheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding() // #10: footer lifts above soft-keyboard (no-op under adjustResize)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    // #1 (K13): prose subtitle -> Inter bodyMedium, not mono labelMedium.
                    Text(
                        text = "Exercise Notes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = requestDismiss) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close exercise notes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text("Current Note", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            text = if (historicalNotes.isNotEmpty()) "History (${historicalNotes.size})" else "History",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            // #5: fixed min-height mid-section dampens the height jump between tabs.
            Box(modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)) {
                when (selectedTab) {
                    0 -> IronLogTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 6,
                        singleLine = false,
                        placeholder = { Text("e.g. slow tempo, seat height 4, pause at bottom") }
                    )

                    1 -> when {
                        isLoadingHistory -> LoadingArea(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp),
                            label = "Loading previous notes"
                        )

                        historicalNotes.isEmpty() -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No previous notes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }

                        else -> {
                            val listState = rememberLazyListState()
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .heightIn(max = 280.dp)
                                    .scrollAwareFadeEdgesVertical(
                                        color = MaterialTheme.colorScheme.surface,
                                        canScrollUp = listState.canScrollBackward,
                                        canScrollDown = listState.canScrollForward
                                    ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                            items(historicalNotes, key = { it.first }) { (dateStr, noteStr) ->
                                // Uge-tag følger appens standard for historik.
                                val weekTag = remember(dateStr) {
                                    runCatching {
                                        LocalDate.parse(
                                            dateStr,
                                            DateTimeFormatter.ofPattern(
                                                "EEE, MMM d, yyyy",
                                                Locale.ENGLISH
                                            )
                                        )
                                    }.getOrNull()?.let { d ->
                                        val today = LocalDate.now()
                                        val thisWeekStart = today.with(DayOfWeek.MONDAY)
                                        val lastWeekStart = thisWeekStart.minusWeeks(1)
                                        when {
                                            d >= thisWeekStart -> "This Week"
                                            d >= lastWeekStart -> "Last Week"
                                            else -> null
                                        }
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = dateStr,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = DataFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (weekTag != null) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = weekTag,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(
                                                                horizontal = 6.dp,
                                                                vertical = 2.dp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    notesText = noteStr
                                                    selectedTab = 0
                                                }
                                            ) {
                                                Text(
                                                    "Copy to note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = noteStr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
            Spacer(Modifier.height(24.dp))
            // #5: footer ALWAYS present with fixed height — bottom edge + thumb-zone
            // dismiss affordance never vanish on tab switch.
            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronLogTertiaryButton(
                        onClick = requestDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    if (isClearMode) {
                        // Destructive clear gets its own signifier — never a blue "Save"
                        // that deletes. Error tone is contextual (modal the user opened),
                        // not persistent row noise, so K12/K28 hold.
                        IronLogTertiaryButton(
                            onClick = {
                                onSaveNotes(null)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Note", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        IronLogPrimaryButton(
                            text = "Save Note",
                            onClick = {
                                onSaveNotes(notesText.takeIf { it.isNotBlank() })
                                onDismiss()
                            },
                            enabled = saveEnabled,
                            modifier = Modifier.weight(1f),
                            height = SecondaryActionHeight
                        )
                    }
                }
            } else {
                IronLogTertiaryButton(
                    onClick = requestDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

