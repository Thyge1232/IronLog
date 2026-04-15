package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.PlateCalculator
import java.util.Locale

enum class AdjustType { WEIGHT, REPS, RPE }

// (Husk også dine andre imports)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExerciseGridCard(
    item: ExerciseWithSets,
    isExpanded: Boolean,                     // 🆕 Ekstern prop
    onToggleExpand: (Boolean) -> Unit,       // 🆕 Ekstern callback
    barbellWeight: Double,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit, // ← erstattet
    onSwap: () -> Unit,
    isDragging: Boolean = false,
    onChangeBarbell: (Double) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: () -> Unit,
    dragHandle: (@Composable () -> Unit)? = null
) {
    // 1. LOKAL STATE (overlever scroll og rotation)
    var showDeleteExerciseDialog by remember { mutableStateOf(false) }

    val borderColor = when (item.fatigueStatus) {
        AnalyticsCalculator.FatigueStatus.CRITICAL -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        AnalyticsCalculator.FatigueStatus.WARNING -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
        else -> if (isDragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.outlineVariant
    }

    val completedCount = item.sets.count { it.isCompleted }
    val totalCount = item.sets.size

    // Delete Dialog
    if (showDeleteExerciseDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteExerciseDialog = false },
            title = { Text("Delete exercise?") },
            text = { Text("All sets will be deleted.") },
            confirmButton = {
                TextButton(onClick = { onDeleteExercise(); showDeleteExerciseDialog = false }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteExerciseDialog = false }) { Text("Annuller") }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .border(1.dp, borderColor, MaterialTheme.shapes.large),
        // 2. INGEN onClick PÅ CARD HER!
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // --- HEADER OMRÅDE ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 3. Drag handle vises i venstre side (hvis den findes)
                dragHandle?.invoke()

                // 4. DET KLIKBARE OMRÅDE (Håndterer Expand OG Long-press)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (dragHandle != null) 8.dp else 0.dp)
                        .combinedClickable(
                            onClick = { onToggleExpand(!isExpanded) },   // 🆕
                            onLongClick = { showDeleteExerciseDialog = true } // Slet
                        )
                        .padding(vertical = 4.dp) // Gør klik-området lidt højere
                ) {
                    Text(
                        text = item.template?.name ?: "Exercise",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                        // Fjernet pointerInput herfra!
                    )
                    Text(
                        text = "Goal: ${item.exercise.targetReps} reps @ RPE  ${item.exercise.targetRpe}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // 5. Badges (vises kun hvis kortet er lukket)
                if (!isExpanded && totalCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (completedCount == totalCount) Color(0xFF16A34A).copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "$completedCount/$totalCount",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (completedCount == totalCount) Color(0xFF16A34A)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                // 6. Swap Button
                IconButton(onClick = onSwap) {
                    Icon(
                        Icons.Default.SwapHoriz,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // --- EXPANDED CONTENT (SETS) ---
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        "SET",
                        modifier = Modifier.weight(0.15f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "KG",
                        modifier = Modifier.weight(0.35f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "REPS",
                        modifier = Modifier.weight(0.25f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "RPE",
                        modifier = Modifier.weight(0.25f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                item.sets.forEach { set ->
                    UnifiedSetRow(
                        set = set,
                        barbellWeight = barbellWeight,
                        onToggleCompleted = { isCompleted -> onLogSet(set.id, isCompleted) },
                        onUpdateSet = { weight, reps, rpe ->              // 🆕 parameter
                            onUpdateSet(set.id, weight, reps, rpe)},                         onChangeBarbell = onChangeBarbell,
                        onDelete = { onDeleteSet(set.id) }
                    )
                }

                Button(
                    onClick = onAddSet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ADD SET")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedSetRow(
    set: SetInput,
    barbellWeight: Double,
    onToggleCompleted: (Boolean) -> Unit,
    onUpdateSet: (weight: Double, reps: Int, rpe: Float?) -> Unit,  // 🆕 rpe parameter
    onChangeBarbell: (Double) -> Unit,
    onDelete: () -> Unit,
    targetWeight: Double? = null,
    targetReps: Int? = null,
    targetRpe: Float? = null   // 🆕 targetRpe
) {
    var localWeight by remember { mutableDoubleStateOf(set.weight) }
    var localReps by remember { mutableIntStateOf(set.reps) }
    var localRpe by remember { mutableStateOf(set.rpe) }   // 🆕
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(set.weight, set.reps, set.rpe) {
        if (!isDragging) {
            localWeight = set.weight
            localReps = set.reps
            localRpe = set.rpe
        }
    }

    fun commitChanges() {
        isDragging = false
        if (localWeight != set.weight || localReps != set.reps || localRpe != set.rpe) {
            onUpdateSet(localWeight, localReps, localRpe)
        }
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var activeAdjustType by remember { mutableStateOf<AdjustType?>(null) }
    var showPlateCalc by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // --- Dialogs ---
    when (activeAdjustType) {
        AdjustType.WEIGHT -> QuickAdjustDialog(
            title = "Weight (KG)",
            currentValue = localWeight,
            step = 2.5,
            onDismiss = { activeAdjustType = null },
            onValueConfirmed = { newWeight ->
                localWeight = newWeight
                activeAdjustType = null
                commitChanges()
            }
        )
        AdjustType.REPS -> QuickAdjustDialog(
            title = "Reps",
            currentValue = localReps.toDouble(),
            step = 1.0,
            onDismiss = { activeAdjustType = null },
            onValueConfirmed = { newReps ->
                localReps = newReps.toInt()
                activeAdjustType = null
                commitChanges()
            }
        )
        AdjustType.RPE -> QuickAdjustDialog(
            title = "RPE",
            currentValue = localRpe?.toDouble() ?: 8.0,
            displayValue = localRpe?.let { formatRpe(it) } ?: "",
            step = 0.5,
            minValue = 0.0,
            maxValue = 10.0,
            onDismiss = { activeAdjustType = null },
            onValueConfirmed = { newRpe ->
                localRpe = newRpe.toFloat()
                activeAdjustType = null
                commitChanges()
            }
        )
        null -> {}
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete set?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteConfirm = false }) {
                    Text("DELETE", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPlateCalc) {
        PlateCalculatorBottomSheet(
            targetWeight = localWeight,
            currentBarbell = barbellWeight,
            onDismiss = { showPlateCalc = false },
            onChangeBarbell = onChangeBarbell,
            onApplyWeight = { newWeight ->
                localWeight = newWeight
                commitChanges()
            }
        )
    }

    key(set.id) {   // Fjern isCompleted fra key for at undgå at afbryde animation
        val dismissState = rememberSwipeToDismissBoxState(
            positionalThreshold = { with(density) { 100.dp.toPx() } }
        )

        LaunchedEffect(dismissState.currentValue) {
            if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                val isDone = dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleCompleted(isDone)
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
        }

        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                val isSwiping = dismissState.targetValue != SwipeToDismissBoxValue.Settled
                val color = if (isSwiping) {
                    if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) Color(
                        0xFF16A34A
                    )
                    else MaterialTheme.colorScheme.error
                } else Color.Transparent
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(color, RoundedCornerShape(8.dp))
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    if (isSwiping) {
                        val icon =
                            if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Icons.Default.Check else Icons.Default.Close
                        Icon(icon, null, tint = Color.White)
                    }
                }
            }
        ) {
            val isCompleted = set.isCompleted
            val rowAlpha by animateFloatAsState(if (isCompleted) 0.4f else 1f, label = "alpha")

            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .alpha(rowAlpha)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(8.dp)
                    )
            ) {
                // Inde i SwipeToDismissBox -> Surface -> Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)   // 🆕 Mellemrum mellem bokse
                ) {
                    // SET kolonne – kun tekst, ingen boks omkring
                    Text(
                        text = "${set.setNumber}",
                        modifier = Modifier
                            .weight(0.15f)
                            .pointerInput(Unit) {
                                detectTapGestures(onLongPress = { showDeleteConfirm = true })
                            },
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // KG kolonne
                    SwipeAdjustCell(
                        currentValue = localWeight,
                        displayValue = formatWeight(localWeight),
                        isCompleted = set.isCompleted,
                        modifier = Modifier.weight(0.35f),
                        step = 2.5,
                        onValueChange = { newWeight -> isDragging = true; localWeight = newWeight },
                        onCommit = { commitChanges() },
                        onTap = { if (!set.isCompleted) activeAdjustType = AdjustType.WEIGHT },
                        onLongPress = { if (!set.isCompleted) showPlateCalc = true }
                    )

                    // REPS kolonne
                    SwipeAdjustCell(
                        currentValue = localReps.toDouble(),
                        displayValue = localReps.toString(),
                        isCompleted = set.isCompleted,
                        modifier = Modifier.weight(0.25f),
                        step = 1.0,
                        onValueChange = { newReps ->
                            isDragging = true; localReps = newReps.toInt()
                        },
                        onCommit = { commitChanges() },
                        onTap = { if (!set.isCompleted) activeAdjustType = AdjustType.REPS }
                    )

                    // RPE kolonne
                    SwipeAdjustCell(
                        currentValue = localRpe?.toDouble() ?: 0.0,
                        displayValue = localRpe?.let { formatRpe(it) } ?: "-",
                        isCompleted = set.isCompleted,
                        modifier = Modifier.weight(0.25f),
                        step = 0.5,
                        targetValue = targetRpe?.toDouble(),
                        minValue = 0.0,
                        maxValue = 10.0,
                        onValueChange = { newRpe -> isDragging = true; localRpe = newRpe.toFloat() },
                        onCommit = { commitChanges() },
                        onTap = { if (!set.isCompleted) activeAdjustType = AdjustType.RPE }
                    )
                }
            }
        }
    }
    }
private fun formatRpe(rpe: Float): String {
    return if (rpe % 1.0 == 0.0) rpe.toInt().toString() else "%.1f".format(rpe)
}
private fun formatWeight(weight: Double): String {
    return if (weight % 1.0 == 0.0) weight.toInt().toString() else weight.toString()
}


@Composable
fun QuickAdjustDialog(
    title: String,
    currentValue: Double,
    displayValue: String = currentValue.let {
        if (it % 1 == 0.0) it.toInt().toString() else it.toString()
    },
    step: Double,
    minValue: Double = 0.0,
    maxValue: Double = Double.MAX_VALUE,
    onDismiss: () -> Unit,
    onValueConfirmed: (Double) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var textValue by remember { mutableStateOf(displayValue) }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val current = textValue.toDoubleOrNull() ?: 0.0
                            val newVal = (current - step).coerceAtLeast(0.0)
                            textValue = if (newVal % 1 == 0.0) newVal.toInt()
                                .toString() else newVal.toString()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }, Modifier
                            .size(56.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(12.dp)
                            )
                    ) { Icon(Icons.Default.Remove, null) }

                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { textValue = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .width(120.dp)
                            .padding(horizontal = 8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )

                    IconButton(
                        onClick = {
                            val current = textValue.toDoubleOrNull() ?: 0.0
                            val newVal = current + step
                            textValue = if (newVal % 1 == 0.0) newVal.toInt()
                                .toString() else newVal.toString()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }, Modifier
                            .size(56.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(12.dp)
                            )
                    ) { Icon(Icons.Default.Add, null) }
                }
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = {
                        onValueConfirmed(
                            textValue.toDoubleOrNull() ?: currentValue
                        ); onDismiss()
                    }, Modifier
                        .fillMaxWidth()
                        .height(56.dp), shape = RoundedCornerShape(12.dp)
                ) { Text("CONFIRM", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorBottomSheet(
    targetWeight: Double,
    currentBarbell: Double,
    onDismiss: () -> Unit,
    onChangeBarbell: (Double) -> Unit,
    onApplyWeight: (Double) -> Unit

) {
    val calc = remember(targetWeight, currentBarbell) {
        PlateCalculator.calculate(
            targetWeight,
            currentBarbell
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Plate Math",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${targetWeight} kg",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row { calc.platesPerSide.forEach { PlateVisual(it) } }
                Box(
                    Modifier
                        .width(60.dp)
                        .height(20.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(4.dp)
                        ), Alignment.Center
                ) {
                    Text(
                        "${currentBarbell}kg",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row { calc.platesPerSide.reversed().forEach { PlateVisual(it) } }
            }
            Spacer(Modifier.height(32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15.0, 20.0, 25.0).forEach {
                    FilterChip(
                        selected = currentBarbell == it,
                        onClick = { onChangeBarbell(it) },
                        label = { Text("${it}kg") })
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    onApplyWeight(targetWeight)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply ${targetWeight}kg")
            }
        }
    }
}


@Composable
fun PlateVisual(weight: Double) {
    val (color, h, w) = when (weight) {
        25.0 -> Triple(Color(0xFFE53935), 100.dp, 18.dp)
        20.0 -> Triple(Color(0xFF1E88E5), 90.dp, 16.dp)
        15.0 -> Triple(Color(0xFFFFB300), 80.dp, 14.dp)
        else -> Triple(Color.Gray, 40.dp, 8.dp)
    }
    Box(
        Modifier
            .padding(horizontal = 1.dp)
            .height(h)
            .width(w)
            .background(color, RoundedCornerShape(2.dp))
            .border(1.dp, Color.Black.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
    )
}

@Composable
fun EmptyStateLayout(
    title: String,
    subtitle: String?,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButton1Text: String,
    onSecondary1Click: () -> Unit,
    secondaryButton2Text: String,
    onSecondary2Click: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(32.dp))

        // Primær knap
        Button(
            onClick = onPrimaryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text(primaryButtonText, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sekundær 1 (Copy from History)
        OutlinedButton(
            onClick = onSecondary1Click,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(Icons.Default.Refresh, null)
            Spacer(Modifier.width(8.dp))
            Text(secondaryButton1Text)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sekundær 2 (Import from Templates)
        OutlinedButton(
            onClick = onSecondary2Click,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.List, null)
            Spacer(Modifier.width(8.dp))
            Text(secondaryButton2Text)
        }
    }
}

@Composable
fun PostSessionFlashScreen(
    summary: AnalyticsCalculator.SessionSummary,
    isToday: Boolean,                           // 🆕
    activePeriodization: ProgramPeriodization?, // 🆕
    onAdvanceWeek: () -> Unit,                  // 🆕
    onExport: () -> Unit,
    onDone: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.LocalFireDepartment,
                null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(80.dp)
            )
            Text(
                "Workout Completed!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "⏱️ ${summary.durationMinutes} min  ·  🏋️ ${summary.totalTonnage.toInt()} kg",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(32.dp))

            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "STRENGTH",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (summary.prsBroken > 0) {
                        Text(
                            "👑 ${summary.prsBroken} new PRs!",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    summary.topLiftName?.let {
                            Text("$it: +${String.format(Locale.US, "%.1f", summary.topLiftDelta)} kg e1RM",
                            color = Color(0xFF16A34A),
                            fontWeight = FontWeight.Medium
                        )

                    }
                }
            }

            // 🆕 Uge‑avancement knap (kun i dag og hvis periodisering findes)
            if (isToday && activePeriodization != null) {
                TextButton(
                    onClick = onAdvanceWeek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Text("🏁 Finish Week ${activePeriodization.weekNumber} → Week ${activePeriodization.weekNumber + 1}")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                ) {
                    Text("CSV")
                }
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                ) {
                    Text("DONE")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveySheet(onDismiss: () -> Unit, onSubmit: (Int?, Int?, Int?) -> Unit) {
    val haptic = LocalHapticFeedback.current
    var sleep by remember { mutableIntStateOf(6) }
    var stress by remember { mutableIntStateOf(4) }
    var rpe by remember { mutableIntStateOf(8) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Great Work! 🔥",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            RatingSelector(
                "Sleep Quality",
                sleep,
                { sleep = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                mapOf(0 to "😫", 4 to "😐", 10 to "🤩")
            )
            RatingSelector(
                "Life Stress",
                stress,
                { stress = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                mapOf(0 to "🧘", 4 to "😐", 10 to "🤯")
            )
            RatingSelector(
                "Session RPE",
                rpe,
                { rpe = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                mapOf(0 to "🛌", 6 to "💦", 10 to "💀")
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = { onSubmit(sleep, stress, rpe) }, modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) { Text("Save & Finish") }
        }
    }
}

@Composable
fun RatingSelector(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    emojis: Map<Int, String>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0, 2, 4, 6, 8, 10).forEach { option ->
                val isSelected = value == option
                Surface(
                    onClick = { onValueChange(option) },
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(50.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(emojis[option] ?: "", fontSize = 18.sp)
                        Text(
                            option.toString(),
                            fontSize = 10.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}@Composable
fun SwipeAdjustCell(
    currentValue: Double,
    displayValue: String,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    step: Double = 1.0,
    targetValue: Double? = null,   // 🆕 Target placeholder
    onValueChange: (Double) -> Unit,
    minValue: Double = 0.0,          // 🆕
    maxValue: Double = Double.MAX_VALUE,  // 🆕
    onCommit: () -> Unit,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }

    var dragStartValue by remember { mutableDoubleStateOf(currentValue) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }

    val isEmpty = currentValue == 0.0
    val showPlaceholder = isEmpty && targetValue != null && targetValue > 0.0 && !isCompleted

    Surface(
        color = if (isCompleted) Color.Transparent
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .border(
                width = 1.dp,
                color = if (isCompleted) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(isCompleted) {
                if (isCompleted) return@pointerInput
                detectTapGestures(
                    onTap = {
                        if (showPlaceholder) {
                            // Ét-tap accept af target
                            onValueChange(targetValue!!)
                            onCommit()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else {
                            onTap()
                        }
                    },
                    onLongPress = { onLongPress?.invoke() }
                )
            }
            .pointerInput(isCompleted) {
                if (isCompleted) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = {
                        dragStartValue = currentValue
                        totalDrag = 0f
                        lastStep = 0
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                        val steps = (-totalDrag / dragStepThresholdPx).toInt()
                        val newValue = (dragStartValue + steps * step).coerceAtLeast(0.0)
                            .coerceIn(minValue, maxValue)   // 🔧 Tilføj begrænsning
                        if (steps != lastStep) {
                            lastStep = steps
                            onValueChange(newValue)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        totalDrag = 0f
                        onCommit()
                    },
                    onDragCancel = {
                        onValueChange(dragStartValue)
                        totalDrag = 0f
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (showPlaceholder) {
                Text(
                    text = formatDisplayValue(targetValue!!, step),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            } else {
                Text(
                    text = displayValue,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// Hjælpefunktion til at formatere targetValue korrekt (heltal hvis step >= 1, ellers 1 decimal)
private fun formatDisplayValue(value: Double, step: Double): String {
    return if (step >= 1.0) {
        value.toInt().toString()
    } else {
        "%.1f".format(value)
    }
}