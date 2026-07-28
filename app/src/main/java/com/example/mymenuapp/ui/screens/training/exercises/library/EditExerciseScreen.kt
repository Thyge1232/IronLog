package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.FlowChipGroup
import com.example.mymenuapp.ui.components.IncrementSelector
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.screens.training.program.create.scrollAwareFadeEdges
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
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
    onSaved: (name: String) -> Unit,
    viewModel: EditExerciseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved(uiState.name.trim().ifBlank { "Exercise" })
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }
    val canSave = uiState.name.isNotBlank() && uiState.primaryMuscle != null && !uiState.isSaving
    val missingLabel = remember(uiState.name, uiState.primaryMuscle) {
        val missing = buildList {
            if (uiState.name.isBlank()) add("Name")
            if (uiState.primaryMuscle == null) add("Primary Muscle")
        }
        if (missing.isEmpty()) null else "Required: ${missing.joinToString(", ")}"
    }
    BackHandler(enabled = uiState.isDirty) { viewModel.requestDiscard() }
    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDiscard() },
            title = { Text("Discard Changes?", fontWeight = FontWeight.Bold) },
            text = { Text("You have unsaved changes. Are you sure you want to leave?") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDiscard(); onBack() }) {
                    Text(
                        "DISCARD",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDiscard() }) { Text("KEEP EDITING") }
            }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                Column {
                    if (!uiState.isSaving && missingLabel != null) {
                        Text(
                            text = missingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )
                    }
                    Button(
                        onClick = { viewModel.saveExercise() },
                        enabled = canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(BottomBarPadding)
                            .height(PrimaryActionHeight),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            "SAVE EXERCISE",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
// Efter: EditExerciseScreen.kt — samme sted
// CE-1 option C: on CREATE, start Secondary expanded so the multi-select square
// markers (U24 "square = many") are visible on arrival — early learning of the
// single-vs-multi rule, since U24 forbids a leadingIcon on single-select chips.
// EDIT keeps load-driven behaviour (expand only when pre-filled). Manual collapse
// via the header chevron still works in both modes.
        var secondaryExpanded by remember { mutableStateOf(exerciseId == -1L) }
        LaunchedEffect(uiState.isLoading) {
            if (!uiState.isLoading) {
                secondaryExpanded = uiState.secondaryMuscles.isNotEmpty() || exerciseId == -1L
            }
        }
        LaunchedEffect(uiState.isLoading) {
            if (!uiState.isLoading) {
                secondaryExpanded = uiState.secondaryMuscles.isNotEmpty()
            }
        }
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = ScreenPadding,
                    top = 0.dp,
                    end = ScreenPadding,
                    bottom = ScreenPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "preview") { ExercisePreviewCard(uiState) }                                  // P4-14
                item(key = "name") {
                    IndustrialSectionCard(title = "Name *") {                                                     // P3-12 + P3-10
                        OutlinedTextField(
                            value = uiState.name, onValueChange = viewModel::updateName,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("e.g. Incline Dumbbell Press") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            singleLine = true, shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        if (uiState.isDirty && uiState.name.isBlank()) {
                            Text(
                                "Name is required",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                item(key = "primary") {
                    IndustrialSectionCard(title = "Primary Muscle *") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MuscleGroup.entries.forEach { muscle ->
                                val label = muscle.name.replace("_", " ").lowercase()
                                    .replaceFirstChar { it.uppercase() }
                                IronLogFilterChip(
                                    selected = uiState.primaryMuscle == muscle,
                                    onClick = { viewModel.setPrimaryMuscle(muscle) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (uiState.isDirty && uiState.primaryMuscle == null) {
                            Text(
                                "Select a primary muscle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
                item(key = "secondary") {
                    IndustrialSectionCard(
                        title = "Secondary Muscles",
                        onHeaderClick = { secondaryExpanded = !secondaryExpanded },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (uiState.secondaryMuscles.isNotEmpty()) {
                                    Text(
                                        text = uiState.secondaryMuscles.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (secondaryExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (secondaryExpanded) "Collapse" else "Expand",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    ) {
                        AnimatedVisibility(visible = secondaryExpanded) {
                            FlowChipGroup(
                                items = MuscleGroup.entries.filter { it != uiState.primaryMuscle }
                                    .toImmutableList(),
                                selected = uiState.secondaryMuscles,
                                onSelect = { muscle -> viewModel.toggleSecondaryMuscle(muscle) },
                                multiSelect = true
                            )
                        }
                    }
                }
                item(key = "equipment") {
                    IndustrialSectionCard(title = "Equipment") {
                        FlowChipGroup(
                            items = EquipmentType.entries.toImmutableList(),
                            selected = setOfNotNull(uiState.equipment),
                            onSelect = { equip -> viewModel.setEquipment(equip) })
                    }
                }
                if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                    item(key = "brand") {
                        IndustrialSectionCard(title = "Brand") {
                            val brandListState = rememberLazyListState()
                            val brandCanLeft by remember { derivedStateOf { brandListState.canScrollBackward } }
                            val brandCanRight by remember { derivedStateOf { brandListState.canScrollForward } }
                            LazyRow(
                                state = brandListState,
                                // CE-5: widen fade 0.12 -> 0.18 so the clipped trailing brand chip reads as a soft
                                // peek, not a hard cut. Fade color stays surfaceVariant (= card bg, U2); only the
                                // zone width changes. Mirrors library #4-sem for cross-screen consistency.
                                modifier = Modifier.fillMaxWidth().scrollAwareFadeEdges(MaterialTheme.colorScheme.surfaceVariant, brandCanLeft, brandCanRight, fadeFraction = 0.18f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(brandPresets, key = { it }) { brand ->

                                    IronLogFilterChip(
                                        selected = brand.equals(
                                            uiState.brand.trim(),
                                            ignoreCase = true
                                        ),
                                        onClick = { viewModel.setBrand(brand) },
                                        label = { Text(brand) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.brand, onValueChange = viewModel::setBrand,
                                modifier = Modifier.fillMaxWidth(),
                                // CE-2: placeholder states the chip<->field mapping while empty ("pick a preset
                                // OR type custom"). When filled, editability is inherent to the M3 text field
                                // (tap -> caret + keyboard); no pencil/floating-label is added because that would
                                // break the form's "section-title + placeholder, no floating label" convention
                                // (the Name field has none) and add noise against Nielsen #8.
                                placeholder = { Text("Pick a preset or type custom…") },
                                singleLine = true, shape = MaterialTheme.shapes.medium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    }
                    item(key = "increment") {
                        IndustrialSectionCard(title = "Preferred Increment (kg)") {
                            IncrementSelector(
                                value = uiState.preferredIncrementKg,
                                onValueChange = viewModel::setPreferredIncrement
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ExercisePreviewCard(state: EditExerciseUiState) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = DataFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (state.primaryMuscle != null) {
                    Text(
                        text = state.primaryMuscle.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.name.ifBlank { "Untitled Exercise" },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (state.name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.5f
                        )
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaLabel = remember(state.equipment, state.brand) {
                        val equipStr = state.equipment?.name?.replace("_", " ")?.lowercase()
                            ?.replaceFirstChar { it.uppercase() }
                        when {
                            equipStr != null && state.brand.isNotBlank() -> "$equipStr · ${state.brand}"
                            equipStr != null -> equipStr
                            state.brand.isNotBlank() -> state.brand
                            else -> null
                        }
                    }
                    if (metaLabel != null) {
                        Text(
                            text = metaLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (state.equipment != null && state.equipment != EquipmentType.BODYWEIGHT) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "${fmtInc(state.preferredIncrementKg)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}


