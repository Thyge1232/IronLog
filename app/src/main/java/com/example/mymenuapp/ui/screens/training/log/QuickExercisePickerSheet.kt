package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.lastPerformanceLabel
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuickExercisePickerSheet(
    exercises: ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>,
    selectedIds: ImmutableSet<Long>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onToggle: (Long) -> Unit,
    onConfirm: () -> Unit,
    onCreateExercise: () -> Unit,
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
    // Side 0 er "All"; muskelsiderne følger efter, så chip og side deler ét indeks.
    val pagerState = rememberPagerState(pageCount = { tabs.size + 1 })
    // SW-01: resultater kommer asynkront; land på den erstattede øvelses fane, når de findes.
    var landedOnReplacing by rememberSaveable { mutableStateOf(!isSwapMode || replacing == null) }
    val coroutineScope = rememberCoroutineScope()
    var selectedEquipmentName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedEquipment = remember(selectedEquipmentName) {
        selectedEquipmentName?.let { name -> EquipmentType.entries.firstOrNull { it.name == name } }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .drop(1)
            .collect {
                selectedEquipmentName = null
            }
    }
    LaunchedEffect(tabs) {
        if (!landedOnReplacing && tabs.isNotEmpty()) {
            val idx = tabs.indexOf(replacing?.primaryMuscles?.firstOrNull())
            pagerState.scrollToPage(if (idx >= 0) idx + 1 else 0)
            landedOnReplacing = true
        } else if (pagerState.currentPage >= tabs.size + 1 && tabs.isNotEmpty()) {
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
                closeContentDescription = if (isSwapMode) "Close swap exercise" else "Close add exercise",
                subtitle = if (isSwapMode && replacing != null) "Replacing ${replacing.name}" else null
            ) {
                Text(
                    text = if (isSwapMode) "Swap exercise" else "Add exercise",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        },
        footer = {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogPrimaryButton(
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onConfirm()
                    },
                    enabled = selectedIds.isNotEmpty(),
                    height = PrimaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            isSwapMode -> "Swap exercise"
                            selectedIds.isEmpty() -> "Select exercises"
                            else -> "Add ${selectedIds.size} ${
                                if (selectedIds.size == 1) "exercise" else "exercises"
                            }"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                // Tavlen (C1-Picker) lægger "Create new exercise" under den primære handling i footeren.
                IronLogTertiaryButton(
                    text = "Create new exercise",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onCreateExercise()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    border = BorderStroke(0.dp, Color.Transparent),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IronLogSheetSearchField(
                value = localQuery,
                onValueChange = { newQuery ->
                    localQuery = newQuery
                    onSearchChange(newQuery)
                },
                placeholder = "Search exercises",
                modifier = Modifier.padding(top = 4.dp)
            )
            if (tabs.isNotEmpty()) {
                PickerFilterBars(
                    pagerState = pagerState,
                    tabs = tabs,
                    exercises = exercises,
                    selectedEquipment = selectedEquipment,
                    onSelectEquipment = { selectedEquipmentName = it?.name },
                    isSwapMode = isSwapMode,
                    replacing = replacing,
                    onSelectPage = { page ->
                        coroutineScope.launch { pagerState.animateScrollToPage(page) }
                    }
                )
            }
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
                    key = { page -> if (page == 0) "ALL" else tabs.getOrNull(page - 1)?.name ?: page },
                    modifier = Modifier.weight(1f)
                ) { page ->
                    val muscleGroup = tabs.getOrNull(page - 1)
                    val allExercises = remember(page, tabs, exercises) {
                        if (page == 0) {
                            tabs.flatMap { exercises[it].orEmpty() }.distinctBy { it.exercise.id }
                        } else {
                            muscleGroup?.let { exercises[it] }.orEmpty()
                        }
                    }
                    val filteredExercises = remember(allExercises, selectedEquipment, isSwapMode, replacing) {
                        val equipFilter = selectedEquipment
                        allExercises.filter { meta ->
                            (!isSwapMode || meta.exercise.id != replacing?.id) &&
                                (equipFilter == null || meta.exercise.equipment == equipFilter)
                        }
                    }
                    val onlyReplacing = isSwapMode && allExercises.isNotEmpty() &&
                        allExercises.all { it.exercise.id == replacing?.id }
                    if (filteredExercises.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = when {
                                        searchQuery.isNotBlank() && muscleGroup != null -> "No matches in ${
                                            muscleGroup.displayName()
                                        }"

                                        searchQuery.isNotBlank() -> "No exercises match \"$searchQuery\""

                                        onlyReplacing && muscleGroup != null ->
                                            "${replacing?.name} is the only exercise in this group"

                                        onlyReplacing -> "${replacing?.name} is the only exercise"

                                        selectedEquipment != null && muscleGroup != null -> "No ${
                                            selectedEquipment?.name?.replace("_", " ")?.lowercase(Locale.ENGLISH)
                                        } exercises in this group"

                                        selectedEquipment != null -> "No ${
                                            selectedEquipment?.name?.replace("_", " ")?.lowercase(Locale.ENGLISH)
                                        } exercises"

                                        muscleGroup != null -> "No exercises in this group"

                                        else -> "No exercises available"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (onlyReplacing && muscleGroup != null && searchQuery.isBlank()) {
                                    IronLogTertiaryButton(
                                        text = "Show all muscles",
                                        onClick = {
                                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
                                        }
                                    )
                                }
                            }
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
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredExercises, key = { it.exercise.id }) { meta ->
                                val id = meta.exercise.id
                                ExercisePickerRow(
                                    exercise = meta.exercise,
                                    isSelected = id in selectedIds,
                                    isSingleSelect = isSwapMode,
                                    lastPerformanceLabel = lastPerformanceLabel(meta, today),
                                    onClick = { onToggle(id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PickerFilterBars(
    pagerState: PagerState,
    tabs: List<MuscleGroup>,
    exercises: ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>,
    selectedEquipment: EquipmentType?,
    onSelectEquipment: (EquipmentType?) -> Unit,
    isSwapMode: Boolean,
    replacing: Exercise?,
    onSelectPage: (Int) -> Unit
) {
    val currentPage by remember(pagerState) { derivedStateOf { pagerState.currentPage } }
    val muscleScrollState = rememberScrollState()
    val muscleCanLeft by remember { derivedStateOf { muscleScrollState.canScrollBackward } }
    val muscleCanRight by remember { derivedStateOf { muscleScrollState.canScrollForward } }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Muscle",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollAwareFadeEdges(
                        SheetContainer,
                        muscleCanLeft,
                        muscleCanRight,
                        fadeFraction = 0.08f
                    )
                    .horizontalScroll(muscleScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogFilterChip(
                    selected = currentPage == 0,
                    onClick = { onSelectPage(0) },
                    label = { Text("All") }
                )
                tabs.forEachIndexed { index, muscleGroup ->
                    val isSelected = currentPage == index + 1
                    val label = muscleGroup.displayName()
                    IronLogFilterChip(
                        selected = isSelected,
                        onClick = { onSelectPage(index + 1) },
                        label = { Text(label) }
                    )
                }
            }
        }
        val pageExercises = remember(currentPage, tabs, exercises) {
            if (currentPage == 0) {
                tabs.flatMap { exercises[it].orEmpty() }.distinctBy { it.exercise.id }
            } else {
                tabs.getOrNull(currentPage - 1)?.let { exercises[it] }.orEmpty()
            }
        }
        val availableEquipment = remember(pageExercises, isSwapMode, replacing) {
            pageExercises.filter { !isSwapMode || it.exercise.id != replacing?.id }
                .mapNotNull { it.exercise.equipment }.distinct()
                .sortedBy { it.name }
        }
        if (availableEquipment.isNotEmpty()) {
            val equipScrollState = rememberScrollState()
            val equipCanLeft by remember { derivedStateOf { equipScrollState.canScrollBackward } }
            val equipCanRight by remember { derivedStateOf { equipScrollState.canScrollForward } }
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Equipment",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scrollAwareFadeEdges(
                            SheetContainer,
                            equipCanLeft,
                            equipCanRight,
                            fadeFraction = 0.08f
                        )
                        .horizontalScroll(equipScrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IronLogFilterChip(
                        selected = selectedEquipment == null,
                        onClick = { onSelectEquipment(null) },
                        label = { Text("All") }
                    )
                    availableEquipment.forEach { equip ->
                        IronLogFilterChip(
                            selected = selectedEquipment == equip,
                            onClick = {
                                onSelectEquipment(if (selectedEquipment == equip) null else equip)
                            },
                            label = { Text(equipmentLabel(equip, null) ?: equip.name) }
                        )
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
    // MB-01/UI-005: én brand-regel, så vælger og kort viser samme udstyrstekst.
    val supporting = listOfNotNull(
        equipmentLabel(exercise.equipment, exercise.brand),
        lastPerformanceLabel
    ).joinToString("\n").ifEmpty { null }
    IronLogSelectableRow(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 64.dp),
        supportingText = supporting,
        role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
        showTrailingCheck = isSingleSelect,
        leading = if (isSingleSelect) null else ({ SelectionMark(selected = isSelected) })
    ) {
        Text(
            text = exercise.name,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SelectionMark(selected: Boolean) {
    // 12dp-firkant (MaterialTheme.shapes.medium = ActionShape): DESIGN.md:266/290, owner_decisions #24.
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            )
        }
    }
}

private fun MuscleGroup.displayName(): String =
    name.replace("_", " ").lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }
