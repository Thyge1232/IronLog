package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetFilterChip
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.lastPerformanceLabel
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/** One spelling of an equipment name for chip and row: "Machine", not "MACHINE". */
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
    today: LocalDate,
    modifier: Modifier = Modifier,
    isSwapMode: Boolean = false,
    replacing: Exercise? = null
) {
    var localQuery by rememberSaveable { mutableStateOf(searchQuery) }

    LaunchedEffect(searchQuery) {
        if (searchQuery != localQuery) {
            localQuery = searchQuery
        }
    }
    val haptic = LocalHapticFeedback.current
    val tabs = remember(exercises) { exercises.keys.sortedBy { it.name } }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    // SW-01: resultater kommer asynkront; land på den erstattede øvelses fane, når de findes.
    var landedOnReplacing by remember { mutableStateOf(!isSwapMode || replacing == null) }
    val coroutineScope = rememberCoroutineScope()
    var selectedEquipment by remember { mutableStateOf<EquipmentType?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect {
            selectedEquipment = null
        }
    }
    LaunchedEffect(tabs) {
        if (!landedOnReplacing && tabs.isNotEmpty()) {
            pagerState.scrollToPage(tabs.indexOf(replacing?.primaryMuscles?.firstOrNull()).coerceAtLeast(0))
            landedOnReplacing = true
        } else if (pagerState.currentPage >= tabs.size && tabs.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Dumbbell,
                closeContentDescription = if (isSwapMode) "Close swap exercise" else "Close add exercises"
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isSwapMode) "Swap exercise" else "Add exercises")
                    if (isSwapMode && replacing != null) {
                        Text(
                            text = "Replacing ${replacing.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = when {
                    isSwapMode -> "Swap exercise"
                    selectedIds.isEmpty() -> "Select exercises"
                    else -> "Add ${selectedIds.size} ${if (selectedIds.size == 1) "exercise" else "exercises"}"
                },
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onConfirm()
                },
                primaryEnabled = selectedIds.isNotEmpty()
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp)
            ) {
                IronLogSheetSearchField(
                    value = localQuery,
                    onValueChange = { newQuery ->
                        localQuery = newQuery
                        onSearchChange(newQuery)
                    },
                    placeholder = "Search exercises"
                )
            }
            if (tabs.isNotEmpty()) {
                val muscleScrollState = rememberScrollState()
                val muscleCanLeft by remember { derivedStateOf { muscleScrollState.canScrollBackward } }
                val muscleCanRight by remember { derivedStateOf { muscleScrollState.canScrollForward } }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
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
                            val label = muscleGroup.name.replace("_", " ").lowercase()
                                .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                            IronLogSheetFilterChip(
                                selected = isSelected,
                                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                                label = label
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
                                SheetContainer,
                                equipCanLeft,
                                equipCanRight,
                                fadeFraction = 0.08f
                            )
                            .horizontalScroll(equipScrollState)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IronLogSheetFilterChip(
                            selected = selectedEquipment == null,
                            onClick = { selectedEquipment = null },
                            label = "All"
                        )
                        availableEquipment.forEach { equip ->
                            IronLogSheetFilterChip(
                                selected = selectedEquipment == equip,
                                onClick = {
                                    selectedEquipment =
                                        if (selectedEquipment == equip) null else equip
                                },
                                label = equip.displayLabel()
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
                    modifier = Modifier.weight(1f)
                ) { page ->
                    val muscleGroup = tabs.getOrNull(page) ?: return@HorizontalPager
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
                                        muscleGroup.name.replace("_", " ")
                                    }"

                                    selectedEquipment != null -> "No ${
                                        selectedEquipment?.name?.replace("_", " ")?.lowercase()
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
                                    color = SheetContainer,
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
        }
    }
}

@Composable
private fun ExercisePickerRow(
    exercise: Exercise,
    isSelected: Boolean,
    isSingleSelect: Boolean = false,
    lastPerformanceLabel: String? = null,
    onClick: () -> Unit
) {
    // MB-01: brand erstatter "Machine" kun på MACHINE; et stangmærke er en præference, ikke identitet.
    val shownEquipment = exercise.equipment?.takeUnless { equip ->
        equip == EquipmentType.MACHINE && !exercise.brand.isNullOrBlank()
    }
    val supporting = listOfNotNull(
        shownEquipment?.displayLabel(),
        exercise.brand?.takeIf { it.isNotBlank() },
        lastPerformanceLabel
    ).joinToString("
").ifEmpty { null }
    IronLogSelectableRow(
        selected = isSelected,
        onClick = onClick,
        supportingText = supporting,
        role = if (isSingleSelect) Role.RadioButton else Role.Checkbox
    ) {
        Text(text = exercise.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
