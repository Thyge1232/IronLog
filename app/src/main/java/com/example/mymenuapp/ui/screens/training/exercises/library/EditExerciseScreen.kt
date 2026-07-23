package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.screens.training.program.create.horizontalFadeEdges
import com.example.mymenuapp.ui.screens.training.program.create.scrollAwareFadeEdges
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

// 🆕 OPTIMERING: Statisk lagring af presets (GC-aflastning)
private val INCREMENT_PRESETS = listOf(1.0f, 1.25f, 2.0f, 2.5f, 5.0f).toImmutableList()

// List of common brands for chips
val brandPresets = listOf(
    "Hammer Strength", "Watson", "Prime", "Gym80",
    "Rogue", "Technogym", "Matrix", "Cybex", "Eleiko",
    "Nautilus", "Life Fitness", "Precor", "Other"
).toImmutableList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExerciseScreen(
    exerciseId: Long,
    onBack: () -> Unit,
    viewModel: EditExerciseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()   // P1-2
    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) { if (uiState.isSaved) onBack() }
    val canSave = uiState.name.isNotBlank() && uiState.primaryMuscle != null && !uiState.isSaving
    BackHandler(enabled = uiState.isDirty) { viewModel.requestDiscard() }   // P1-1: fanger system-back
    if (uiState.showDiscardDialog) {                                        // P1-1
        AlertDialog(
            onDismissRequest = { viewModel.cancelDiscard() },
            title = { Text("Discard Changes?", fontWeight = FontWeight.Bold) },
            text = { Text("You have unsaved changes. Are you sure you want to leave?") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDiscard(); onBack() }) {
                    Text("DISCARD", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDiscard() }) { Text("KEEP EDITING") }
            }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CompactIndustrialTopBar(
                title = if (exerciseId == -1L) "CREATE EXERCISE" else "EDIT EXERCISE",
                onBack = { if (uiState.isDirty) viewModel.requestDiscard() else onBack() }  // P1-1
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Button(
                    onClick = { viewModel.saveExercise() },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(BottomBarPadding)
                        .height(PrimaryActionHeight),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("SAVE EXERCISE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else {
            var secondaryExpanded by remember { mutableStateOf(false) }
            LaunchedEffect(uiState.isLoading) {
                if (!uiState.isLoading) {
                    secondaryExpanded = uiState.secondaryMuscles.isNotEmpty()
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(start = ScreenPadding, top = 0.dp, end = ScreenPadding, bottom = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "preview") { ExercisePreviewCard(uiState) }                                  // P4-14
                item(key = "name") {
                    IndustrialSectionCard(title = "NAME *") {                                                     // P3-12 + P3-10
                        OutlinedTextField(
                            value = uiState.name, onValueChange = viewModel::updateName,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("e.g. Incline Dumbbell Press") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            singleLine = true, shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface)
                        )
                        if (uiState.isDirty && uiState.name.isBlank()) {
                            Text("Name is required", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                item(key = "primary") {
                    IndustrialSectionCard(title = "PRIMARY MUSCLE *") {                                           // P3-8 (1 scrollbar række) + P3-10
                        val primaryMuscleListState = rememberLazyListState()
                        val primaryCanLeft by remember { derivedStateOf { primaryMuscleListState.canScrollBackward } }
                        val primaryCanRight by remember { derivedStateOf { primaryMuscleListState.canScrollForward } }
                        LazyRow(
                            state = primaryMuscleListState,
                            modifier = Modifier.fillMaxWidth().scrollAwareFadeEdges(MaterialTheme.colorScheme.surfaceVariant, primaryCanLeft, primaryCanRight),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(MuscleGroup.entries.toList(), key = { it.name }) { muscle ->
                                PowerChip(text = muscle.name.replace("_", " "), isSelected = uiState.primaryMuscle == muscle, onClick = { viewModel.setPrimaryMuscle(muscle) })
                            }
                        }
                        if (uiState.isDirty && uiState.primaryMuscle == null) {
                            Text("Select a primary muscle", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
                item(key = "secondary") {
                    IndustrialSectionCard(
                        title = "SECONDARY MUSCLES",
                        onHeaderClick = { secondaryExpanded = !secondaryExpanded },
                        trailing = {
                            Text(if (uiState.secondaryMuscles.isNotEmpty()) uiState.secondaryMuscles.size.toString() else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(if (secondaryExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    ) {
                        Surface(onClick = { secondaryExpanded = !secondaryExpanded }, color = Color.Transparent, modifier = Modifier.fillMaxWidth().padding(bottom = if (secondaryExpanded) 8.dp else 0.dp)) {
                            Text(if (secondaryExpanded) "Hide" else "Add secondary muscles…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        AnimatedVisibility(visible = secondaryExpanded) {
                            FlowChipGroup(
                                items = MuscleGroup.entries.filter { it != uiState.primaryMuscle }.toImmutableList(),
                                selected = uiState.secondaryMuscles,
                                onSelect = { muscle -> viewModel.toggleSecondaryMuscle(muscle) }
                            )
                        }
                    }
                }
                item(key = "equipment") {
                    IndustrialSectionCard(title = "EQUIPMENT") {                                                  // P3-12
                        FlowChipGroup(items = EquipmentType.entries.toImmutableList(), selected = setOfNotNull(uiState.equipment), onSelect = { equip -> viewModel.setEquipment(equip) })
                    }
                }
                if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                    item(key = "brand") {
                        IndustrialSectionCard(title = "BRAND (OPTIONAL)") {                                       // P3-9 (1 scrollbar række) + P3-12
                            val brandListState = rememberLazyListState()
                            val brandCanLeft by remember { derivedStateOf { brandListState.canScrollBackward } }
                            val brandCanRight by remember { derivedStateOf { brandListState.canScrollForward } }
                            LazyRow(
                                state = brandListState,
                                modifier = Modifier.fillMaxWidth().scrollAwareFadeEdges(MaterialTheme.colorScheme.surfaceVariant, brandCanLeft, brandCanRight),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(brandPresets.toList(), key = { it }) { brand ->
                                    PowerChip(text = brand, isSelected = brand.equals(uiState.brand, ignoreCase = true), onClick = { viewModel.setBrand(brand) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.brand, onValueChange = viewModel::setBrand,
                                modifier = Modifier.fillMaxWidth(), placeholder = { Text("Or type custom brand...") },
                                singleLine = true, shape = MaterialTheme.shapes.medium,
                                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface)
                            )
                        }
                    }
                    item(key = "increment") {
                        IndustrialSectionCard(title = "PREFERRED INCREMENT (KG)") { IncrementSelector(value = uiState.preferredIncrementKg, onValueChange = viewModel::setPreferredIncrement) }
                    }
                }
            }        }
    }
}



@Composable
private fun ExercisePreviewCard(state: EditExerciseUiState) {   // P4-14
    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("PREVIEW", style = MaterialTheme.typography.labelSmall.copy(fontFamily = DataFontFamily), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = state.name.ifBlank { "Exercise name" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.equipment?.let {
                            val label = buildString { append(it.name); state.brand.takeIf { b -> b.isNotBlank() }?.let { b -> append(" · $b") } }
                            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (state.equipment != null && state.equipment != EquipmentType.BODYWEIGHT) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(text = "${fmtInc(state.preferredIncrementKg)} kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> FlowChipGroup(
    items: ImmutableList<T>,
    selected: Set<T>,
    onSelect: (T) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
    ) {
        items.forEach { item ->
            val isSelected = selected.contains(item)
            PowerChip(
                text = item.toString().replace("_", " "),
                isSelected = isSelected,
                onClick = { onSelect(item) }
            )
        }
    }
}

@Composable
private fun PowerChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun IncrementSelector(value: Float, onValueChange: (Float) -> Unit) {
    val hasPresetMatch = INCREMENT_PRESETS.any { kotlin.math.abs(value - it) < 0.001f }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        INCREMENT_PRESETS.forEach { inc ->
            PowerChip(text = "${fmtInc(inc)}kg", isSelected = kotlin.math.abs(value - inc) < 0.001f, onClick = { onValueChange(inc) })
        }
        if (!hasPresetMatch) {
            Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.small) {
                Text(text = "${fmtInc(value)}kg".uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }

    }
}