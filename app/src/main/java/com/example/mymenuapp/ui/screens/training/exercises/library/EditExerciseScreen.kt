package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.FlowRow

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup


// List of common brands for chips
val brandPresets = listOf(
    "Hammer Strength", "Watson", "Prime", "Arsenal",
    "Rogue", "Technogym", "Matrix", "Cybex", "Eleiko",
    "Nautilus", "Life Fitness", "Precor", "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExerciseScreen(
    exerciseId: Long,
    onBack: () -> Unit,
    viewModel: EditExerciseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) { if (uiState.isSaved) onBack() }

    val canSave = uiState.name.isNotBlank() && uiState.primaryMuscle != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }
                Text(
                    text = if (exerciseId == -1L) "CREATE EXERCISE" else "EDIT EXERCISE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                // Knappen i topbaren kan fjernes, da den ligger i bottomBar
            }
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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(56.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("SAVE EXERCISE", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Navn
                item {
                    SectionHeader("NAME")
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = viewModel::updateName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("e.g. Incline Dumbbell Press") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }

                // Primær muskelgruppe
                item {
                    SectionHeader("PRIMARY MUSCLE")
                    FlowChipGroup(
                        items = MuscleGroup.values().toList(),
                        selected = setOfNotNull(uiState.primaryMuscle),
                        onSelect = { muscle -> viewModel.setPrimaryMuscle(muscle) },
                        isMultiSelect = false
                    )
                }

                // Sekundære muskelgrupper
                item {
                    SectionHeader("SECONDARY MUSCLES")
                    FlowChipGroup(
                        items = MuscleGroup.values().filter { it != uiState.primaryMuscle },
                        selected = uiState.secondaryMuscles,
                        onSelect = { muscle -> viewModel.toggleSecondaryMuscle(muscle) },
                        isMultiSelect = true
                    )
                }

                // Udstyr
                item {
                    SectionHeader("EQUIPMENT")
                    FlowChipGroup(
                        items = EquipmentType.values().toList(),
                        selected = setOfNotNull(uiState.equipment),
                        onSelect = { equip -> viewModel.setEquipment(equip) },
                        isMultiSelect = false
                    )
                }

                // Betinget: Brand og Increment (kun hvis IKKE Bodyweight)
                if (uiState.equipment != EquipmentType.BODYWEIGHT) {
                    // Brand
                    item {
                        SectionHeader("BRAND (OPTIONAL)")
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            FlowChipGroup(
                                items = brandPresets,
                                selected = setOfNotNull(uiState.brand.takeIf { it.isNotBlank() }),
                                onSelect = { brand -> viewModel.setBrand(brand) },
                                isMultiSelect = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = uiState.brand,
                                onValueChange = viewModel::setBrand,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Or type custom brand...") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    }

                    // Increment
                    item {
                        SectionHeader("PREFERRED INCREMENT (KG)")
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

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}



@Composable
fun <T> FlowChipGroup(
    items: List<T>,
    selected: Set<T>,
    onSelect: (T) -> Unit,
    isMultiSelect: Boolean // Denne parameter er unødvendig og kan fjernes
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start), // Erstatter mainAxisSpacing
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)      // Erstatter crossAxisSpacing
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
fun PowerChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun IncrementSelector(value: Float, onValueChange: (Float) -> Unit) {
    val increments = listOf(1.0f, 1.25f, 2.0f, 2.5f, 5.0f)
    val hasPresetMatch = increments.any { kotlin.math.abs(value - it) < 0.001f }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        increments.forEach { inc ->
            PowerChip(
                text = "${inc}kg",
                isSelected = kotlin.math.abs(value - inc) < 0.001f,
                onClick = { onValueChange(inc) }
            )
        }
        if (!hasPresetMatch) {
            PowerChip(text = "${value}kg", isSelected = true, onClick = {})
        }
    }
}
