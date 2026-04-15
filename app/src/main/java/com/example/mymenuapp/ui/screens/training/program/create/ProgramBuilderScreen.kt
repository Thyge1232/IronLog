package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.screens.training.nav.Screen
import kotlinx.serialization.json.Json

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramBuilderScreen(
    onBack: () -> Unit,
    onActivateProgram: (Long) -> Unit,
    navController: NavController,
    viewModel: ProgramBuilderViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = currentBackStackEntry?.savedStateHandle
    val selectedExerciseId = savedStateHandle?.get<Long>("selected_exercise_id")
    val addingToDayId = savedStateHandle?.get<Long>("adding_to_day_id")

    LaunchedEffect(selectedExerciseId, addingToDayId) {
        if (selectedExerciseId != null && addingToDayId != null) {
            viewModel.onExerciseSelected(addingToDayId, selectedExerciseId)
            savedStateHandle.remove<Long>("selected_exercise_id")
            savedStateHandle.remove<Long>("adding_to_day_id")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collect { message ->
            val result = snackbarHostState.showSnackbar(message = message, actionLabel = "Fortryd")
            if (result == SnackbarResult.ActionPerformed) viewModel.undoLastDelete()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccess.collect { programId -> onActivateProgram(programId) }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, // FIX: Grå baggrund i Light Mode
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // FIX: Kompakt Row i stedet for TopAppBar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Program Builder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (uiState.lastSavedText.isNotEmpty()) {
                        Text(
                            uiState.lastSavedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Button(
                    onClick = { viewModel.saveProgramFinal() },
                    enabled = uiState.canSave && !uiState.isSaving,
                    shape = MaterialTheme.shapes.small
                ) {
                    if (uiState.isSaving) CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    else Text("SAVE", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (uiState.isLoading) {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            } else {
                // Program Navn - Gjort mere tydeligt
                OutlinedTextField(
                    value = uiState.programName,
                    onValueChange = { viewModel.onProgramNameChange(it) },
                    placeholder = { Text("Program Name (e.g. PPL x Arnold)") },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    singleLine = true
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(uiState.days, key = { it.id.toString() }) { day ->
                        DayAccordionCard(
                            day = day,
                            isExpanded = uiState.expandedDayId == day.id, // 🆕 Tilføjet tilbage!
                            onToggle = { viewModel.toggleDayExpanded(day.id) }, // 🆕 Tilføjet tilbage!
                            onNameChange = { viewModel.updateDayName(day.id, it) },
                            onAddExercise = {
                                navController.currentBackStackEntry?.savedStateHandle?.set("adding_to_day_id", day.id)
                                navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
                            },
                            onRemoveDay = { viewModel.removeDay(day.id) },
                            onUpdateSlot = { slotId, update -> viewModel.updateExerciseSlot(day.id, slotId, update) },
                            onRemoveSlot = { slotId -> viewModel.removeExerciseFromDay(day.id, slotId) }
                        )
                    }

                    item {
                        OutlinedButton(
                            onClick = { viewModel.addDay() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("ADD TRAINING DAY", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayAccordionCard(
    day: WorkoutDayDraft,
    isExpanded: Boolean, // 🆕 Tilbage!
    onToggle: () -> Unit, // 🆕 Tilbage!
    onNameChange: (String) -> Unit,
    onAddExercise: () -> Unit,
    onRemoveDay: () -> Unit,
    onUpdateSlot: (Long, (ExerciseSlotDraft) -> ExerciseSlotDraft) -> Unit,
    onRemoveSlot: (Long) -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete day?") },
            text = { Text("Are you sure you want to delete '${day.name}'?") },
            confirmButton = {
                TextButton(onClick = { onRemoveDay(); showDeleteDialog = false }) {
                    Text("DELETE", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("CANCEL") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            // ✅ HEADER – GØR KLIKBAR IGEN!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() } // Gør hele headeren klikbar
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = day.name,
                    onValueChange = onNameChange,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                }

                // ✅ PIL TILBAGE! Viser om dagen er åben eller lukket
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ✅ PAKKET IND I ANIMATED_VISIBILITY IGEN!
            AnimatedVisibility(visible = isExpanded) {
                Column {
                    // Liste af øvelser
                    day.exercises.forEachIndexed { index, slot ->
                        key(slot.id) { // Sikrer at øvelserne beholder deres egen expand-state
                            PowerExerciseSlot(
                                slot = slot,
                                onUpdate = { onUpdateSlot(slot.id, it) },
                                onRemove = { onRemoveSlot(slot.id) }
                            )
                            if (index < day.exercises.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }

                    // Tilføj øvelse knap
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(onClick = onAddExercise, shape = RoundedCornerShape(8.dp)) {
                            Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                            Text("Exercise", Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun PowerExerciseSlot(
    slot: ExerciseSlotDraft,
    onUpdate: ((ExerciseSlotDraft) -> ExerciseSlotDraft) -> Unit,
    onRemove: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showCustomConfig by remember { mutableStateOf(false) }
    var isRpeFromConfig by remember { mutableStateOf(false) }

    // ✅ FIX 1: rememberSaveable overlever scroll i LazyColumn.
    // ✅ FIX 2: Default er kun åben for nye øvelser (temp ID <= 0).
    var isExpanded by rememberSaveable(slot.id.toString()) {
        mutableStateOf(slot.id <= 0L)
    }

    val haptic = LocalHapticFeedback.current

    val strategy = remember(slot.progressionStrategyJson) {
        try {
            if (slot.progressionStrategyJson.isNullOrEmpty()) null
            else Json.decodeFromString(ProgressionStrategy.RpeAuto.serializer(), slot.progressionStrategyJson)
        } catch (e: Exception) {
            null
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        // ❌ animateContentSize() er fjernet herfra for at undgå animations-konflikt!
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 1.dp
    ) {
        Column {
            // HEADER - Klikbar for at folde ud/ind
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(12.dp)
            ) {
                Icon(
                    Icons.Default.DragHandle,
                    null,
                    Modifier.size(24.dp).padding(end = 8.dp),
                    tint = Color.LightGray
                )

                // Navn og "Collapsed Summary"
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        slot.exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Black
                    )

                    // Hvis den er klappet sammen, vis en hurtig opsummering
                    if (!isExpanded) {
                        Text(
                            text = "${slot.sets} sæt x ${slot.reps} reps @ RPE ${slot.rpe}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        strategy?.let {
                            Text(
                                text = buildSummaryText(it),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Indikator pil (Chevron)
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Toggle expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp)
                )

                // Slet knap
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, null, tint = Color.Gray)
                }
            }

            // INDHOLD - Smooth AnimatedVisibility
            // ✅ FIX 3: Perfekt transition uden jank
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {

                    Spacer(Modifier.height(4.dp))

                    // Overskrifter (pixel perfekt grid match)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(
                            "SET", Modifier.weight(1f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "REPS", Modifier.weight(1f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "KG", Modifier.weight(1.5f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "RPE", Modifier.weight(1f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(48.dp)) // Plads til lyn-ikon
                    }

                    // Input-række
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f)) {
                            CompactInputField(
                                value = slot.sets,
                                onValueChange = { v -> onUpdate { it.copy(sets = v) } }
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            CompactInputField(
                                value = slot.reps,
                                onValueChange = { v -> onUpdate { it.copy(reps = v) } }
                            )
                        }
                        Box(Modifier.weight(1.5f)) {
                            CompactInputField(
                                value = slot.weight,
                                onValueChange = { v -> onUpdate { it.copy(weight = v) } },
                                placeholder = "Auto"
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            CompactInputField(
                                value = slot.rpe,
                                onValueChange = { v ->
                                    if (!isRpeFromConfig) {
                                        onUpdate { it.copy(rpe = v) }
                                    }
                                }
                            )
                        }

                        // Lyn-ikon (48dp touch target)
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (strategy != null) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = if (strategy != null) "Progression: RPE ${strategy.targetRpe}" else "Progression: off",
                                    tint = if (strategy != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("HIT Standard (RPE 9 • 2x backoffs)") },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val newJson = createHitStandardJson(slot)
                                        isRpeFromConfig = true
                                        onUpdate {
                                            it.copy(
                                                progressionStrategyJson = newJson,
                                                rpe = "9.0"
                                            )
                                        }
                                        isRpeFromConfig = false
                                        showMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Straight Sets (RPE 8 • no backoffs)") },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val newJson = createStraightSetsJson(slot)
                                        isRpeFromConfig = true
                                        onUpdate {
                                            it.copy(
                                                progressionStrategyJson = newJson,
                                                rpe = "8.0"
                                            )
                                        }
                                        isRpeFromConfig = false
                                        showMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("None (Manual)") },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdate { it.copy(progressionStrategyJson = null) }
                                        showMenu = false
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Custom...") },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showCustomConfig = true
                                        showMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Summary-række under inputfelterne (vises kun når udfoldet)
                    strategy?.let {
                        val summaryText = buildSummaryText(it)
                        val summaryColor = when {
                            it.backoffSetCount == 0 -> MaterialTheme.colorScheme.secondary
                            it.targetRpe >= 9.0f -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = summaryColor,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                    }
                }
            }
        }

        // Custom bottom sheet
        if (showCustomConfig) {
            CustomProgressionBottomSheet(
                initialJson = slot.progressionStrategyJson,
                slot = slot,
                onDismiss = { showCustomConfig = false },
                onSave = { newJson, newRpe ->
                    isRpeFromConfig = true
                    onUpdate {
                        it.copy(
                            progressionStrategyJson = newJson,
                            rpe = newRpe
                        )
                    }
                    isRpeFromConfig = false
                    showCustomConfig = false
                }
            )
        }
    }
}
@Composable
fun CompactInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = ""
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(placeholder, style = TextStyle(color = Color.Gray, fontSize = 14.sp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), // Giver nummer-tastatur
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
fun InputColumn(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = ""
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, style = TextStyle(color = Color.Gray, fontSize = 14.sp))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}