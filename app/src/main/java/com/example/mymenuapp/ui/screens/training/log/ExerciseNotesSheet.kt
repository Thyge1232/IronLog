package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.IronLogSheetSubtitle
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val NOTES_HISTORY_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseNotesSheet(
    exerciseName: String,
    initialNotes: String,
    exerciseId: Long,
    onDismiss: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>>,
    /** Callers pass the TimeSource-derived date. */
    today: LocalDate,
    initialPinnedNotes: String = "",
    onSavePinnedNotes: ((String?) -> Unit)? = null
) {
    val hasPinSupport = onSavePinnedNotes != null
    val trimmedInitialSession = initialNotes.trim()
    val trimmedInitialPinned = initialPinnedNotes.trim()
    val hasSeparatePinnedCue = hasPinSupport &&
        trimmedInitialSession.isNotEmpty() &&
        trimmedInitialPinned.isNotEmpty() &&
        trimmedInitialSession != trimmedInitialPinned
    val effectiveInitialText = when {
        trimmedInitialSession.isNotEmpty() -> initialNotes
        hasPinSupport -> initialPinnedNotes
        else -> ""
    }
    val initialPinnedState = hasPinSupport && !hasSeparatePinnedCue && trimmedInitialPinned.isNotEmpty()

    var notesText by rememberSaveable { mutableStateOf(effectiveInitialText) }
    var pinToExercise by rememberSaveable { mutableStateOf(initialPinnedState) }
    var keepExistingPinnedCue by rememberSaveable { mutableStateOf(hasSeparatePinnedCue) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var historicalNotes by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    // En kilde til "ændret": styrer både dismiss-guard og Save-knappens tilstand.
    val trimmedCurrent = notesText.trim()
    val isTextDirty = trimmedCurrent != effectiveInitialText.trim()
    val isPinDirty = hasPinSupport && (pinToExercise != initialPinnedState)
    val isExistingCueRemoved = hasSeparatePinnedCue && !keepExistingPinnedCue
    val isDirty = isTextDirty || isPinDirty || isExistingCueRemoved
    val isEmpty = trimmedCurrent.isEmpty()
    val hadInitial = effectiveInitialText.trim().isNotEmpty()
    val isClearMode = isEmpty && (hadInitial || isExistingCueRemoved)
    val saveEnabled = !isEmpty && isDirty

    val requestDismiss: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    // Scrim-tap fanges, så uslettede ændringer ikke tabes uden bekræftelse.
    val isDirtyNow by rememberUpdatedState(isDirty)
    val notesSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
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
            dismissLabel = "Keep editing",
            icon = Lucide.Trash2
        )
    }

    IronLogBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = notesSheetState,
        header = {
            ExerciseNotesHeader(exerciseName)
        },
        footer = {
            if (selectedTab == 0) {
                // Rydning af noten: footerens primærknap i error-tone (destruktiv handling).
                val scheme = MaterialTheme.colorScheme
                val footerScheme = if (isClearMode) {
                    scheme.copy(primary = scheme.error, onPrimary = scheme.onError)
                } else scheme
                MaterialTheme(colorScheme = footerScheme) {
                    IronLogSheetFooter(
                        primaryText = if (isClearMode) "Clear note" else "Save note",
                        onPrimaryClick = {
                            if (isClearMode) {
                                if (!hasPinSupport || trimmedInitialSession.isNotEmpty()) {
                                    onSaveNotes(null)
                                }
                                if (hasPinSupport && trimmedInitialPinned.isNotEmpty()) {
                                    onSavePinnedNotes?.invoke(null)
                                }
                            } else {
                                val value = notesText.takeIf { it.isNotBlank() }
                                if (hasPinSupport && pinToExercise) {
                                    onSavePinnedNotes?.invoke(value)
                                    if (trimmedInitialSession.isNotEmpty()) {
                                        onSaveNotes(null)
                                    }
                                } else {
                                    onSaveNotes(value)
                                    if (hasPinSupport && trimmedInitialPinned.isNotEmpty() &&
                                        (!hasSeparatePinnedCue || !keepExistingPinnedCue)
                                    ) {
                                        onSavePinnedNotes?.invoke(null)
                                    }
                                }
                            }
                            onDismiss()
                        },
                        secondaryText = "Cancel",
                        onSecondaryClick = requestDismiss,
                        primaryEnabled = if (isClearMode) true else saveEnabled,
                        primaryIcon = if (isClearMode) Lucide.Trash2 else null
                    )
                }
            } else {
                IronLogSheetFooter(
                    primaryText = "Close",
                    onPrimaryClick = requestDismiss
                )
            }
        }
    ) {
        Spacer(Modifier.height(8.dp))
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = { Text("Current note", fontWeight = FontWeight(650)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        text = if (historicalNotes.isNotEmpty()) "History (${historicalNotes.size})" else "History",
                        fontWeight = FontWeight(650)
                    )
                }
            )
        }
        Spacer(Modifier.height(16.dp))
        // Fast min-height demper højdespringet mellem fanerne.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)
        ) {
            when (selectedTab) {
                0 -> Column(modifier = Modifier.fillMaxWidth()) {
                    if (hasSeparatePinnedCue && keepExistingPinnedCue) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pinned setup cue",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = trimmedInitialPinned,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = { keepExistingPinnedCue = false }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove pinned setup cue",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    IronLogTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 6,
                        singleLine = false,
                        placeholder = { Text("e.g. slow tempo, seat height 4, pause at bottom") }
                    )
                    if (hasPinSupport) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IronLogSettingRow(
                                icon = Icons.Default.PushPin,
                                label = "Pin to exercise",
                                subtitle = "Show as setup cue in future workouts",
                                minHeight = SecondaryActionHeight,
                                modifier = Modifier
                                    .toggleable(
                                        value = pinToExercise,
                                        role = Role.Switch,
                                        onValueChange = { pinToExercise = it }
                                    )
                                    .padding(horizontal = 12.dp)
                            ) {
                                Switch(
                                    checked = pinToExercise,
                                    onCheckedChange = null,
                                    thumbContent = if (pinToExercise) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }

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
                                    color = SheetContainer,
                                    canScrollUp = { listState.canScrollBackward },
                                    canScrollDown = { listState.canScrollForward }
                                ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                historicalNotes,
                                key = { idx, (dateStr, _) -> "$idx-$dateStr" }
                            ) { _, (dateStr, noteStr) ->
                                val weekTag = remember(dateStr, today) {
                                    runCatching {
                                        LocalDate.parse(dateStr, NOTES_HISTORY_DATE_FORMAT)
                                    }.getOrNull()?.let { d ->
                                        val thisWeekStart = today.with(DayOfWeek.MONDAY)
                                        val lastWeekStart = thisWeekStart.minusWeeks(1)
                                        when {
                                            d >= thisWeekStart -> "This week"
                                            d >= lastWeekStart -> "Last week"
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
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight(650),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                                            fontWeight = FontWeight(650),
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
                                                    notesText = appendHistoryNote(notesText, noteStr)
                                                    selectedTab = 0
                                                }
                                            ) {
                                                Text(
                                                    "Copy to note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight(650)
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
    }
}

/** UX-036: historiknoten lægges oveni dagens note, så "Copy to note" ikke sletter det, der er skrevet. */
internal fun appendHistoryNote(current: String, addition: String): String {
    val base = current.trimEnd()
    val extra = addition.trim()
    return when {
        extra.isEmpty() -> base
        base.isBlank() -> extra
        else -> "$base\n$extra"
    }
}

/** Uden X: footeren har Cancel, og to ens afvisninger var B8f-fundet. */
@Composable
private fun ExerciseNotesHeader(exerciseName: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.NotebookPen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Exercise notes",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = exerciseName,
                style = IronLogSheetSubtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
