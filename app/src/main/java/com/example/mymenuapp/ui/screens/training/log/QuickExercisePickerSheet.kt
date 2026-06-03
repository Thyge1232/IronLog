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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuickExercisePickerSheet(
    exercises: Map<MuscleGroup, List<Exercise>>,
    selectedIds: Set<Long>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onToggle: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = remember(exercises) {
        exercises.keys.sortedBy { it.name }
    }

    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    // ✅ Sekundært equipment-filter – resettes ved tab-switch
    var selectedEquipment by remember { mutableStateOf<EquipmentType?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect {
            selectedEquipment = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // ── Sticky Header: Title + Search + Clear ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Exercises",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (selectedIds.isNotEmpty()) {
                        IconButton(onClick = onClearSelection) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear selection",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search exercises...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }

            // ── Muscle Group Tabs (Blue theme) ──
            if (tabs.isNotEmpty()) {
                Surface(
                    tonalElevation = 1.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, muscleGroup ->
                            val isSelected = pagerState.currentPage == index
                            val label = muscleGroup.name
                                .replace("_", " ")
                                .lowercase()
                                .replaceFirstChar { it.uppercase() }

                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                                // ✅ BLUE THEME: primaryContainer når aktiv
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent,
                                tonalElevation = if (isSelected) 2.dp else 0.dp
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    // ✅ BLUE THEME: primary farve på aktiv tekst
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ── Equipment Filter Chips ──
            if (tabs.isNotEmpty()) {
                val currentMuscleGroup = tabs.getOrNull(pagerState.currentPage)
                val availableEquipment = remember(currentMuscleGroup, exercises) {
                    currentMuscleGroup?.let { mg ->
                        exercises[mg]
                            ?.mapNotNull { it.equipment }
                            ?.distinct()
                            ?.sortedBy { it.name }
                            ?: emptyList()
                    } ?: emptyList()
                }

                if (availableEquipment.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedEquipment == null,
                            onClick = { selectedEquipment = null },
                            label = { Text("All", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )

                        availableEquipment.forEach { equip ->
                            FilterChip(
                                selected = selectedEquipment == equip,
                                onClick = {
                                    selectedEquipment = if (selectedEquipment == equip) null else equip
                                },
                                label = {
                                    Text(
                                        text = equip.name.replace("_", " "),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // ── Pager Content ──
            if (tabs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No exercises match \"$searchQuery\""
                        else "No exercises available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f, fill = false)
                ) { page ->
                    val muscleGroup = tabs[page]
                    val allExercises = exercises[muscleGroup] ?: emptyList()

                    // ✅ Anvend equipment-filter client-side
                    val filteredExercises = remember(allExercises, selectedEquipment) {
                        val equipFilter = selectedEquipment // ✅ Local val enables smart cast
                        if (equipFilter == null) allExercises
                        else allExercises.filter { it.equipment == equipFilter }
                    }

                    if (filteredExercises.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No matches in ${muscleGroup.name.replace("_", " ")}"
                                    selectedEquipment != null -> {
                                        val equip = selectedEquipment
                                        "No ${equip?.name?.replace("_", " ")?.lowercase()} exercises in this group"
                                    }
                                    else -> "No exercises in this group"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            items(filteredExercises, key = { it.id }) { exercise ->
                                ExercisePickerRow(
                                    exercise = exercise,
                                    isSelected = exercise.id in selectedIds,
                                    onClick = { onToggle(exercise.id) }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // ── Sticky Footer: Confirm Button ──
            Button(
                onClick = onConfirm,
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
            ) {
                Text(
                    text = if (selectedIds.isEmpty()) "Select exercises"
                    else "Add ${selectedIds.size} Exercise${if (selectedIds.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuickExercisePickerSheet(
    exercises: ImmutableMap<MuscleGroup, ImmutableList<Exercise>>,
    selectedIds: ImmutableSet<Long>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onToggle: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = remember(exercises) { exercises.keys.sortedBy { it.name } }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    var selectedEquipment by remember { mutableStateOf<EquipmentType?>(null) }

    LaunchedEffect(pagerState) { snapshotFlow { pagerState.currentPage }.collect { selectedEquipment = null } }

    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Add Exercises", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (selectedIds.isNotEmpty()) {
                        IconButton(onClick = onClearSelection) { Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear selection", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                OutlinedTextField(
                    value = searchQuery, onValueChange = onSearchChange, placeholder = { Text("Search exercises...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, singleLine = true,
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
            }
            if (tabs.isNotEmpty()) {
                Surface(tonalElevation = 1.dp, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, muscleGroup ->
                            val isSelected = pagerState.currentPage == index
                            val label = muscleGroup.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
                            Surface(
                                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                                tonalElevation = if (isSelected) 2.dp else 0.dp
                            ) {
                                Text(
                                    text = label, style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (tabs.isNotEmpty()) {
                val currentMuscleGroup = tabs.getOrNull(pagerState.currentPage)
                val availableEquipment = remember(currentMuscleGroup, exercises) {
                    currentMuscleGroup?.let { mg -> exercises[mg]?.mapNotNull { it.equipment }?.distinct()?.sortedBy { it.name } ?: emptyList() } ?: emptyList()
                }
                if (availableEquipment.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = selectedEquipment == null, onClick = { selectedEquipment = null }, label = { Text("All", style = MaterialTheme.typography.labelMedium) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.primary))
                        availableEquipment.forEach { equip ->
                            FilterChip(
                                selected = selectedEquipment == equip,
                                onClick = { selectedEquipment = if (selectedEquipment == equip) null else equip },
                                label = { Text(text = equip.name.replace("_", " "), style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
            HorizontalDivider()
            if (tabs.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Text(text = if (searchQuery.isNotBlank()) "No exercises match \"$searchQuery\"" else "No exercises available", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f, fill = false)) { page ->
                    val muscleGroup = tabs[page]
                    val allExercises = exercises[muscleGroup] ?: emptyList<Exercise>()
                    val filteredExercises = remember(allExercises, selectedEquipment) {
                        val equipFilter = selectedEquipment
                        if (equipFilter == null) allExercises else allExercises.filter { it.equipment == equipFilter }
                    }
                    if (filteredExercises.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No matches in ${muscleGroup.name.replace("_", " ")}"
                                    selectedEquipment != null -> "No ${selectedEquipment?.name?.replace("_", " ")?.lowercase()} exercises in this group"
                                    else -> "No exercises in this group"
                                },
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            items(filteredExercises, key = { it.id }) { exercise ->
                                ExercisePickerRow(exercise = exercise, isSelected = exercise.id in selectedIds, onClick = { onToggle(exercise.id) })
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Button(
                onClick = onConfirm, enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(52.dp)
            ) {
                Text(
                    text = if (selectedIds.isEmpty()) "Select exercises" else "Add ${selectedIds.size} Exercise${if (selectedIds.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ExercisePickerRow(exercise: Exercise, isSelected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = exercise.name, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                exercise.equipment?.let { equip -> Text(text = equip.name.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant) }
                exercise.brand?.takeIf { it.isNotBlank() }?.let { brand -> Text(text = brand, style = MaterialTheme.typography.labelSmall, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)) }
            }
            if (isSelected) { Icon(imageVector = Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        }
    }
}