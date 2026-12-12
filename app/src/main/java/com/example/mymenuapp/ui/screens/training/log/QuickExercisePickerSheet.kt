package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.ExerciseFilterBar
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseSelectionCircle
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.isRecentExercise
import com.example.mymenuapp.ui.components.lastPerformanceLabel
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
    replacing: Exercise? = null,
    favoriteIds: ImmutableSet<Long>? = null,
    swapTargetMuscle: MuscleGroup? = null
) {
    var localQuery by rememberSaveable { mutableStateOf(searchQuery) }

    LaunchedEffect(searchQuery) {
        if (searchQuery != localQuery) {
            localQuery = searchQuery
        }
    }
    val haptic = LocalHapticFeedback.current
    val availableMuscles = remember(exercises) { exercises.keys.sortedBy { it.name } }
    // SW-01: resultater kommer asynkront; land på den erstattede øvelses muskelgruppe, når den findes.
    var landedOnReplacing by rememberSaveable {
        mutableStateOf(!isSwapMode || (replacing == null && swapTargetMuscle == null))
    }
    var selectedMuscleName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMuscle = remember(selectedMuscleName, availableMuscles) {
        selectedMuscleName?.let { name -> availableMuscles.firstOrNull { it.name == name } }
    }
    var selectedEquipmentName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedEquipment = remember(selectedEquipmentName) {
        selectedEquipmentName?.let { name -> EquipmentType.entries.firstOrNull { it.name == name } }
    }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var recentOnly by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(availableMuscles) {
        if (!landedOnReplacing && availableMuscles.isNotEmpty()) {
            val targetMuscle = replacing?.primaryMuscles?.firstOrNull() ?: swapTargetMuscle
            selectedMuscleName = targetMuscle?.takeIf { it in availableMuscles }?.name
            landedOnReplacing = true
        }
    }

    val baseExercises = remember(selectedMuscle, availableMuscles, exercises) {
        if (selectedMuscle == null) {
            availableMuscles.flatMap { exercises[it].orEmpty() }.distinctBy { it.exercise.id }
        } else {
            exercises[selectedMuscle].orEmpty()
        }
    }
    val filteredExercises = remember(
        baseExercises,
        selectedEquipment,
        favoritesOnly,
        favoriteIds,
        recentOnly,
        today,
        isSwapMode,
        replacing
    ) {
        val list = baseExercises.filter { meta ->
            (!isSwapMode || meta.exercise.id != replacing?.id) &&
                (selectedEquipment == null || meta.exercise.equipment == selectedEquipment) &&
                (favoriteIds == null || !favoritesOnly || meta.exercise.id in favoriteIds) &&
                (!recentOnly || isRecentExercise(meta.lastPerformedAt, today))
        }
        if (recentOnly) list.sortedByDescending { it.lastPerformedAt ?: Long.MIN_VALUE } else list
    }
    val onlyReplacing = isSwapMode && baseExercises.isNotEmpty() &&
        baseExercises.all { it.exercise.id == replacing?.id }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val showFooter = isSwapMode || selectedIds.isNotEmpty()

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSwapMode) "Swap exercise" else "Add exercise",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onCreateExercise()
                        },
                        modifier = Modifier
                            .heightIn(min = SecondaryActionHeight)
                            .semantics { contentDescription = "Create new exercise" }
                    ) {
                        Icon(
                            imageVector = Lucide.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight(650),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        },
        footer = if (showFooter) {
            {
                IronLogPrimaryButton(
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onConfirm()
                    },
                    enabled = selectedIds.isNotEmpty(),
                    height = PrimaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = when {
                            isSwapMode -> "Swap exercise"
                            selectedIds.size == 1 -> "Add 1 exercise"
                            else -> "Add ${selectedIds.size} exercises"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else null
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
            if (availableMuscles.isNotEmpty()) {
                ExerciseFilterBar(
                    selectedMuscle = selectedMuscle,
                    onSelectMuscle = { selectedMuscleName = it?.name },
                    availableMuscles = availableMuscles,
                    selectedEquipment = selectedEquipment,
                    onSelectEquipment = { selectedEquipmentName = it?.name },
                    availableEquipment = EquipmentType.entries,
                    favoritesOnly = favoritesOnly,
                    onToggleFavoritesOnly = favoriteIds?.let { { favoritesOnly = !favoritesOnly } },
                    recentOnly = recentOnly,
                    onToggleRecentOnly = { recentOnly = !recentOnly },
                    fadeColor = SheetContainer
                )
            }
            if (availableMuscles.isEmpty()) {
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
            } else if (filteredExercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val muscleGroup = selectedMuscle
                        Text(
                            text = when {
                                searchQuery.isNotBlank() && muscleGroup != null ->
                                    "No matches in ${muscleGroup.displayName()}"

                                searchQuery.isNotBlank() ->
                                    "No exercises match \"$searchQuery\""

                                onlyReplacing && muscleGroup != null ->
                                    "${replacing?.name} is the only exercise in this group"

                                onlyReplacing ->
                                    "${replacing?.name} is the only exercise"

                                recentOnly && muscleGroup != null ->
                                    "No recent exercises in ${muscleGroup.displayName()}"

                                recentOnly ->
                                    "No recent exercises"

                                selectedEquipment != null && muscleGroup != null ->
                                    "No ${selectedEquipment.name.replace("_", " ").lowercase(Locale.ENGLISH)} exercises in this group"

                                selectedEquipment != null ->
                                    "No ${selectedEquipment.name.replace("_", " ").lowercase(Locale.ENGLISH)} exercises"

                                muscleGroup != null ->
                                    "No exercises in this group"

                                else ->
                                    "No exercises available"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (onlyReplacing && muscleGroup != null && searchQuery.isBlank()) {
                            IronLogTertiaryButton(
                                text = "Show all muscles",
                                onClick = { selectedMuscleName = null }
                            )
                        }
                    }
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .scrollAwareFadeEdgesVertical(
                            color = SheetContainer,
                            canScrollUp = { listState.canScrollBackward },
                            canScrollDown = { listState.canScrollForward }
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
                            onClick = { onToggle(id) }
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
    val colors = MaterialTheme.colorScheme
    IronLogSelectableRow(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 64.dp),
        supportingText = null,
        role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
        showTrailingCheck = false,
        leading = null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            ExerciseSelectionCircle(
                selected = isSelected,
                idleTint = colors.outline
            )
        }
    }
}
