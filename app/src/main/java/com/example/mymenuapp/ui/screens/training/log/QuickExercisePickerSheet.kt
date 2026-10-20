package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.lastPerformanceLabel
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/**
 * One spelling of an equipment name for the whole sheet: "Machine", not "MACHINE".
 *
 * The chip and the row label built this string separately, and only the chip lowercased it, so the
 * same value appeared in two cases a few rows apart. Shared here so they cannot drift again.
 */
private fun EquipmentType.displayLabel(): String =
    name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuickExercisePickerSheet(
    exercises: ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>,
    selectedIds: ImmutableSet<Long>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onToggle: (Long) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isSwapMode: Boolean = false
) {
    var localQuery by rememberSaveable { mutableStateOf(searchQuery) }
    // Én aflæsning pr. composition frem for én pr. række pr. recomposition. Beregningen
    // selv ligger i lastPerformanceLabel, som tager datoen som parameter og derfor kan testes.
    val today = remember { LocalDate.now() }

    LaunchedEffect(searchQuery) {
        if (searchQuery != localQuery) {
            localQuery = searchQuery
        }
    }
    val haptic = LocalHapticFeedback.current
    val tabs = remember(exercises) { exercises.keys.sortedBy { it.name } }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    var selectedEquipment by remember { mutableStateOf<EquipmentType?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect {
            selectedEquipment = null
        }
    }
    LaunchedEffect(tabs) {
        if (pagerState.currentPage >= tabs.size && tabs.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        // P17: imePadding, not just navigationBarsPadding. The search field and the confirm
        // button live in this same column, so typing a query put the soft keyboard on top of
        // "Add N Exercises" — the one control the sheet exists to reach. Same fix and same
        // reason as the notes sheet's footer (#10) and EditExercise's SAVE bar (A#8).
        Column(modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetPadding, vertical = 8.dp)
            ) {
                IronLogSheetHeader(
                    onClose = onDismiss,
                    closeContentDescription = if (isSwapMode) "Close swap exercise" else "Close add exercises"
                ) {
                    Text(
                        text = if (isSwapMode) "SWAP EXERCISE" else "ADD EXERCISES",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                }
                IronLogTextField(
                    value = localQuery,
                    onValueChange = { newQuery ->
                        localQuery = newQuery
                        onSearchChange(newQuery)
                    },
                    placeholder = { Text("Search exercises...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (localQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                localQuery = ""
                                onSearchChange("")
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }
            if (tabs.isNotEmpty()) {
                val muscleScrollState = rememberScrollState()
                val muscleCanLeft by remember { derivedStateOf { muscleScrollState.canScrollBackward } }
                val muscleCanRight by remember { derivedStateOf { muscleScrollState.canScrollForward } }
                Surface(
                    // S6: `tonalElevation` was here and did nothing — M3 only tints when the colour
                    // IS `surface`. Measured before removal: this band read #F3F4F6, which is
                    // SurfaceVariantLight unchanged.
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // S4, two defects in one line. It was
                            // `horizontalFadeEdges(surface, 0.08f)`, which is literally
                            // `scrollAwareFadeEdges(canScrollLeft = true, canScrollRight = true)` —
                            // so it faded the left edge at scroll position 0, washing out the
                            // selected chip that sits there (measured #EAF2FD against its true
                            // #DBEAFF). And it faded toward `surface` while this row's background is
                            // `surfaceVariant`: the left edge measured #1A1A1A on a #262626 band in
                            // dark, #FDFDFD on #F3F4F6 in light. The equipment row below is correct
                            // as it stands — it really does sit on `surface` (probed #FFFFFF /
                            // #1A1A1A at both ends), which is why only this row changes.
                            // X1's 0.08 is kept: the shared implementation defaults to 0.14.
                            .scrollAwareFadeEdges(
                                MaterialTheme.colorScheme.surfaceVariant,
                                muscleCanLeft,
                                muscleCanRight,
                                fadeFraction = 0.08f
                            )
                            .horizontalScroll(muscleScrollState)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, muscleGroup ->
                            val isSelected = pagerState.currentPage == index
                            val label = muscleGroup.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                            IronLogFilterChip(
                                selected = isSelected,
                                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                                label = {
                                    Text(label, style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            )
                        }
                    }
                }
            }
            if (tabs.isNotEmpty()) {
                val currentMuscleGroup = tabs.getOrNull(pagerState.currentPage)
                val availableEquipment = remember(currentMuscleGroup, exercises) {
                    currentMuscleGroup?.let { mg ->
                        exercises[mg]?.mapNotNull { it.exercise.equipment }?.distinct()?.sortedBy { it.name }
                            ?: emptyList()
                    } ?: emptyList()
                }
                if (availableEquipment.isNotEmpty()) {
                    val equipScrollState = rememberScrollState()
                    val equipCanLeft by remember { derivedStateOf { equipScrollState.canScrollBackward } }
                    val equipCanRight by remember { derivedStateOf { equipScrollState.canScrollForward } }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scrollAwareFadeEdges(
                                MaterialTheme.colorScheme.surface,
                                equipCanLeft,
                                equipCanRight,
                                fadeFraction = 0.08f   // X1: see the note above
                            )
                            .horizontalScroll(equipScrollState)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IronLogFilterChip(
                            selected = selectedEquipment == null,
                            onClick = { selectedEquipment = null },
                            label = { Text("All", style = MaterialTheme.typography.labelMedium) })
                        availableEquipment.forEach { equip ->
                            val label = equip.displayLabel()
                            IronLogFilterChip(
                                selected = selectedEquipment == equip,
                                onClick = {
                                    selectedEquipment =
                                        if (selectedEquipment == equip) null else equip
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }
            HorizontalDivider()
            if (tabs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No exercises match \"$searchQuery\"" else "No exercises available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f, fill = false)
                ) { page ->
                    val muscleGroup =
                        tabs.getOrNull(page) ?: return@HorizontalPager // ✅ Safe bounds-access
                    val allExercises = exercises[muscleGroup] ?: emptyList<ExerciseDao.ExerciseWithMeta>()
                    val filteredExercises = remember(allExercises, selectedEquipment) {
                        val equipFilter = selectedEquipment
                        if (equipFilter == null) allExercises
                        else allExercises.filter { it.exercise.equipment == equipFilter }
                    }
                    if (filteredExercises.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No matches in ${
                                        muscleGroup.name.replace(
                                            "_",
                                            " "
                                        )
                                    }"

                                    selectedEquipment != null -> "No ${
                                        selectedEquipment?.name?.replace(
                                            "_",
                                            " "
                                        )?.lowercase()
                                    } exercises in this group"

                                    else -> "No exercises in this group"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .scrollAwareFadeEdgesVertical(
                                    color = MaterialTheme.colorScheme.surface,
                                    canScrollUp = listState.canScrollBackward,
                                    canScrollDown = listState.canScrollForward
                                ),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            items(filteredExercises, key = { it.exercise.id }) { meta ->
                                val id = meta.exercise.id
                                ExercisePickerRow(
                                    exercise = meta.exercise,
                                    isSelected = id in selectedIds,
                                    isSingleSelect = isSwapMode,
                                    // E5: begge tilstande. E1 begrænsede linjen til swap, fordi
                                    // beslutningen dér er "hvilken af to" — men at tilføje en øvelse
                                    // til dagens session er også et valg, og "Last: 100×5 · 12d ago"
                                    // er det samme svar på det. Ejeren bad om den her 2026-08-17.
                                    lastPerformanceLabel = lastPerformanceLabel(meta, today),
                                    onClick = {
                                        haptic.perform(TouchRole.TICK)
                                        onToggle(id)
                                    })
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            IronLogPrimaryButton(
                text = when {
                    isSwapMode -> "Swap Exercise"
                    selectedIds.isEmpty() -> "Select Exercises"
                    else -> "Add ${selectedIds.size} ${if (selectedIds.size == 1) "Exercise" else "Exercises"}"
                },
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onConfirm()
                },
                enabled = selectedIds.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = SheetPadding, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun ExercisePickerRow(
    exercise: Exercise,
    isSelected: Boolean,
    isSingleSelect: Boolean = false,
    // Færdig tekst, ikke en mode: rækken skal ikke vide hvornår den vises, kun hvad der står.
    lastPerformanceLabel: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }
    ) {
        Row(
            // #5-rest: row-as-target. Hele rækken er allerede clickable via root Surface(onClick)
            // (ripple fuld bredde); her løftes tap-højden til ≥56dp (WCAG 2.2 enhanced / træt
            // hjerne). Checkbox-indikatoren til højre er ren visual uden egen clickable, så et
            // tap midt på rækken og et tap på boksen giver præcis ét toggle — ingen nested click.
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    // P32: the app's two other exercise pickers both cap at two lines; this
                    // one let a user-created name grow the row without limit. Names here are
                    // the user's own ("Iso-Lateral High Row", "Bench Press (Speed)"), so the
                    // length is not bounded by anything the app controls.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // MB-01: on a MACHINE the brand identifies the station and "Machine" adds nothing the
                // name doesn't, so it replaces the word rather than stacking above it — four text
                // lines down to three. MACHINE only: a barbell's brand is a preference, not an identity.
                val shownEquipment = exercise.equipment?.takeUnless { equip ->
                    equip == EquipmentType.MACHINE && !exercise.brand.isNullOrBlank()
                }
                shownEquipment?.let { equip ->
                    Text(
                        // Was `equip.name.replace("_", " ")`, which printed the enum constant as
                        // typed — "MACHINE", "BARBELL" — while the filter chip for the same value
                        // three rows above read "Machine". Same word, two cases, on one screen.
                        text = equip.displayLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        // K18/#1 (SSOT): selected meta = FULL onPrimaryContainer, never a diluted
                        // tint (the 0.7/0.5 alphas were blue-on-blue on the selected fill); unselected
                        // meta = full onSurfaceVariant (the old .copy(0.7f) on white ≈3.3:1 failed AA
                        // on labelSmall). Mirrors subColorFor() — no manual alpha drift.
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                exercise.brand?.takeIf { it.isNotBlank() }?.let { brand ->
                    Text(
                        text = brand,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (lastPerformanceLabel != null) {
                    Text(
                        text = lastPerformanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isSingleSelect) {
                // U3 Single-Select Indikator: Cirkel + Dot
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .border(
                            width = 2.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }
            } else {
                // U24 Multi-Select Indikator: Firkant + Check
                if (isSelected) {
                    // LX19: this box was primaryContainer — the same token the selected ROW
                    // is filled with, so the square vanished (1.00:1 by construction, both
                    // themes) and only the check glyph floated. The indicator changed shape
                    // with state instead of state. Solid primary measures 4.24:1 light /
                    // 3.13:1 dark against the selected row, and filled-primary-with-check is
                    // M3's own checked-checkbox reading.
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.shapes.small
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .border(
                                2.dp,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                MaterialTheme.shapes.small
                            )
                    )
                }
            }
        }
    }
}
