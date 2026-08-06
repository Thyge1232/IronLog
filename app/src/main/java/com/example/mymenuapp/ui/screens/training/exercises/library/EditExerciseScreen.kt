package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IncrementSelector
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale


val brandPresets = listOf(
    "Hammer Strength", "Watson", "Gym80",
    "Technogym", "Matrix", "Eleiko",
    "Nautilus", "Life Fitness", "Precor"
).toImmutableList()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditExerciseScreen(
    exerciseId: Long,
    onBack: () -> Unit,
    onSaved: (name: String) -> Unit,
    viewModel: EditExerciseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }

    // Hoisted state - overlever scroll
    var brandExpanded by remember { mutableStateOf(false) }

    val filteredBrands = remember(uiState.brand) {
        brandPresets.filter { it.contains(uiState.brand.trim(), ignoreCase = true) }
    }

    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSaved(uiState.name.trim().ifBlank { "Exercise" })
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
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
                onBack = { if (uiState.isDirty) viewModel.requestDiscard() else onBack() }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Column {
                    Button(
                        onClick = {
                            val success = viewModel.saveExercise()
                            if (!success) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                coroutineScope.launch { listState.animateScrollToItem(0) }
                            }
                        },
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding() // A#8: Safe insets
                            .imePadding()            // A#8: IME overlap beskyttelse
                            .padding(BottomBarPadding)
                            .height(PrimaryActionHeight),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "SAVE EXERCISE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        var secondaryExpanded by remember { mutableStateOf(false) }
        var advancedExpanded by remember { mutableStateOf(false) }

        LaunchedEffect(uiState.isLoading) {
            if (!uiState.isLoading) {
                secondaryExpanded = uiState.secondaryMuscles.isNotEmpty()
                advancedExpanded = uiState.brand.isNotBlank() || uiState.preferredIncrementKg != 2.5f
            }
        }

        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = ScreenPadding,
                    top = 16.dp,
                    end = ScreenPadding,
                    bottom = ScreenPadding
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp) // #ID 8: Konsekvent 24dp vertikal luft mellem sektioner
            ) {
                // 1. NAME (Obligatorisk)
                item(key = "name") {
                    val isError = uiState.showValidationErrors && uiState.name.isBlank()
                    IndustrialSectionCard(title = "Name *") {
                        IronLogTextField(
                            value = uiState.name,
                            onValueChange = viewModel::updateName,
                            modifier = Modifier.fillMaxWidth(),
                            isError = isError,
                            placeholder = { Text("e.g. Incline Dumbbell Press") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                        )
                        if (isError) {
                            Text(
                                "Name is required",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                            )
                        }
                    }
                }

                // 2. PRIMARY MUSCLE (Obligatorisk - #ID 1: 56dp touch target)
                item(key = "primary") {
                    val isError = uiState.showValidationErrors && uiState.primaryMuscle == null
                    IndustrialSectionCard(title = "Primary Muscle *") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MuscleGroup.entries.forEach { muscle ->
                                val label = muscle.name.replace("_", " ").lowercase()
                                    .replaceFirstChar { it.uppercase() }
                                val isSelected = uiState.primaryMuscle == muscle
                                IronLogFilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.setPrimaryMuscle(muscle) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (isError) {
                            Text(
                                "Select a primary muscle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                            )
                        }
                    }
                }

                // 3. SECONDARY MUSCLES (#ID 5: Rent M3-design uden firkantet [ ] omrids ved uvalgt)
                item(key = "secondary") {
                    IndustrialSectionCard(
                        title = "Secondary Muscles (optional)",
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
                                RowChevron(expanded = secondaryExpanded)

                            }
                        }
                    ) {
                        AnimatedVisibility(visible = secondaryExpanded) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MuscleGroup.entries.filter { it != uiState.primaryMuscle }.forEach { muscle ->
                                        val isSelected = uiState.secondaryMuscles.contains(muscle)
                                        val label = muscle.name.replace("_", " ").lowercase()
                                            .replaceFirstChar { it.uppercase() }
                                        IronLogFilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.toggleSecondaryMuscle(muscle) },
                                            multiSelect = true,
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. EQUIPMENT (Valgfri)
// 4. EQUIPMENT (Valgfri)
                item(key = "equipment") {
                    IndustrialSectionCard(title = "Equipment (optional)") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EquipmentType.entries.forEach { equip ->
                                val isSelected = uiState.equipment == equip
                                val label = equip.name.replace("_", " ").lowercase()
                                    .replaceFirstChar { it.uppercase() }
                                IronLogFilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.setEquipment(equip) }, // antag at der er en setEquipment
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                // 5. ADVANCED DETAILS: BRAND & INCREMENT (#ID 10: Korrekt menu-forankring under feltet uden overlap)
                if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                    item(key = "advanced_details") {
                        IndustrialSectionCard(
                            title = "Brand & Increment (optional)",
                            onHeaderClick = { advancedExpanded = !advancedExpanded },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // B#3: Header summary
                                    val summary = buildString {
                                        if (uiState.brand.isNotBlank()) append(uiState.brand)
                                        if (uiState.brand.isNotBlank() && uiState.preferredIncrementKg != 2.5f) append(" · ")
                                        if (uiState.preferredIncrementKg != 2.5f) {
                                            val inc = uiState.preferredIncrementKg
                                            append(if (inc % 1.0f == 0.0f) "${inc.toInt()} kg" else "${inc} kg")
                                        }
                                    }
                                    if (summary.isNotEmpty()) {
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (advancedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (advancedExpanded) "Collapse" else "Expand",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        ) {
                            AnimatedVisibility(visible = advancedExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // ---- BRAND (ny spinner) ----
// ---- BRAND (ExposedDropdownMenuBox) ----
                                    Column {
                                        Text(
                                            "Brand",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(6.dp))

                                        ExposedDropdownMenuBox(
                                            expanded = brandExpanded,
                                            onExpandedChange = { brandExpanded = it }
                                        ) {
                                            OutlinedTextField(
                                                value = uiState.brand.ifBlank { "Select brand..." }, // A#1: Engelsk
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Brand") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = brandExpanded) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .menuAnchor()
                                            )
                                            ExposedDropdownMenu(
                                                expanded = brandExpanded,
                                                onDismissRequest = { brandExpanded = false },
                                                modifier = Modifier.heightIn(max = 280.dp) // A#2: Max 280dp
                                            ) {
                                                // A#3 & B#5: Neutral farve + Delete ikon
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            "None (remove brand)",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.DeleteOutline,
                                                            null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        viewModel.setBrand("")
                                                        brandExpanded = false
                                                    }
                                                )
                                                HorizontalDivider()
                                                brandPresets.forEach { brand ->
                                                    DropdownMenuItem(
                                                        text = { Text(brand, style = MaterialTheme.typography.bodyLarge) },
                                                        trailingIcon = {
                                                            if (brand == uiState.brand) {
                                                                Icon(
                                                                    Icons.Default.Check,
                                                                    null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        },
                                                        onClick = {
                                                            viewModel.setBrand(brand)
                                                            brandExpanded = false
                                                        }
                                                    )
                                                }
                                                Spacer(Modifier.height(12.dp)) // A#4: 12dp bund-padding
                                            }
                                        }
                                    }
                                    // ---- INCREMENT ----
                                    Column {
                                        Text(
                                            "Preferred Increment (kg)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(6.dp))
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
        }
    }
}