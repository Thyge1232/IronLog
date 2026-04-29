package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.PlateCalculator
import java.util.Locale

enum class AdjustType { WEIGHT, REPS, RPE }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExerciseGridCard(
    item: ExerciseWithSets,
    activeFocusTarget: FocusTarget?,
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit,
    activeInput: ActiveInputTarget?,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    barbellWeight: Double,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: () -> Unit,
    isDragging: Boolean = false,
    onChangeBarbell: (Double) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: () -> Unit,
    dragHandle: (@Composable () -> Unit)? = null
) {
    var showDeleteExerciseDialog by remember { mutableStateOf(false) }

    val borderColor = when (item.fatigueStatus) {
        AnalyticsCalculator.FatigueStatus.CRITICAL -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        AnalyticsCalculator.FatigueStatus.WARNING -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
        else -> if (isDragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
        else MaterialTheme.colorScheme.outlineVariant
    }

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
                TextButton(onClick = { showDeleteExerciseDialog = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp, vertical = 2.dp)  // 🆕 Kun vertikal padding
            .border(1.dp, borderColor, MaterialTheme.shapes.large),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dragHandle?.invoke()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (dragHandle != null) 8.dp else 0.dp)
                        .combinedClickable(
                            onClick = { onToggleExpand(!isExpanded) },
                            onLongClick = { showDeleteExerciseDialog = true }
                        )
                        .padding(vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.template?.name ?: "Exercise",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        item.template?.brand?.takeIf { it.isNotBlank() }?.let { brand ->
                            Text(
                                text = " · $brand",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    item.targetDisplay?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (!isExpanded && item.sets.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.End
                    ) {

                        // Vi viser alle sæt, inklusiv auto-genererede
                        item.sets.forEach { set ->
                            Box(
                                modifier = Modifier
                                    .width(32.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(
                                        if (set.isCompleted)
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                        else
                                            MaterialTheme.colorScheme.primary
                                    )
                            )
                        }
                    }
                }

                IconButton(onClick = onSwap) {
                    Icon(
                        Icons.Default.SwapHoriz,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                // Header Række
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)) {
                    Text(
                        "SET",
                        Modifier.weight(0.15f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "KG",
                        Modifier.weight(0.35f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "REPS",
                        Modifier.weight(0.25f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "RPE",
                        Modifier.weight(0.25f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))


                item.sets.forEach { set ->
                    // 👇 Beregn isFocused her, hvor 'set' findes, og brug 'activeFocusTarget' direkte med ?.
                    val isFocused = activeFocusTarget?.exerciseId == item.exercise.id &&
                            activeFocusTarget?.setNumber == set.setNumber

                    UnifiedSetRow(
                        exerciseId = item.exercise.id,
                        set = set,
                        isFocused = isFocused, // 🆕 Sendes til row
                        activeInput = activeInput,
                        barbellWeight = barbellWeight,
                        onToggleCompleted = { isCompleted -> onLogSet(set.id, isCompleted) },
                        onUpdateSet = { weight, reps, rpe -> onUpdateSet(set.id, weight, reps, rpe) },
                        onCellTap = onCellTap,
                        onChangeBarbell = onChangeBarbell,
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
    exerciseId: Long,
    isFocused: Boolean = false,
    set: SetInput,
    barbellWeight: Double,
    activeInput: ActiveInputTarget?,
    onToggleCompleted: (Boolean) -> Unit,
    onUpdateSet: (weight: Double, reps: Int, rpe: Float?) -> Unit,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onChangeBarbell: (Double) -> Unit,
    onDelete: () -> Unit,
    targetWeight: Double? = null,
    targetReps: Int? = null,
    targetRpe: Float? = null
) {
    var localWeight by remember { mutableDoubleStateOf(set.weight) }
    var localReps by remember { mutableIntStateOf(set.reps) }
    var localRpe by remember { mutableStateOf(set.rpe) }
    var isDragging by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }



    LaunchedEffect(set.weight, set.reps, set.rpe) {
        if (!isDragging) {
            localWeight = set.weight
            localReps = set.reps
            localRpe = set.rpe
        }
    }

    fun commitChanges() {
        isDragging = false
        onUpdateSet(localWeight, localReps, localRpe)
    }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    val isCompleted = set.isCompleted
    val rowAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.3f else 1f,
        label = "rowAlpha"
    )

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete set?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDeleteConfirm = false
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
    var pulseActive by remember(isFocused) { mutableStateOf(isFocused) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            kotlinx.coroutines.delay(2000) // Pulser i 2 sekunder
            pulseActive = false
        }
    }

    val focusAlpha by animateFloatAsState(
        targetValue = if (pulseActive) 0.15f else 0f,
        animationSpec = androidx.compose.animation.core.tween(1000), // Blød fade out
        label = "focusAlpha"
    )
    val focusBorderColor = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent
    key(set.id) {
        val dismissState = rememberSwipeToDismissBoxState(
            positionalThreshold = { with(density) { 80.dp.toPx() } }
        )


        LaunchedEffect(dismissState.currentValue) {
            when (dismissState.currentValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleCompleted(true)   // Højre = complete
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleCompleted(false)  // Venstre = undo
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }

                else -> { /* ignore */
                }
            }
        }

        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = true,
            enableDismissFromEndToStart = true,
            backgroundContent = { /* 🆕 HELT TOM – ingen farve/ikon */ }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(rowAlpha)
                    .background(Color.Transparent)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = focusAlpha))
                    .border(2.dp, focusBorderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 2.dp) // Sikrer border ikke æder content-space
                    .drawBehind {
                        drawLine(
                            color = outlineColor.copy(alpha = 0.3f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // --- SET NUMMER ---
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.15f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showDeleteConfirm = true
                                }
                            )
                        }
                ) {
                    Text(
                        text = "${set.setNumber}",
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                    )
                }

                VerticalGridDivider()

                // --- VÆGT ---
                val weightDisplay =
                    if (activeInput?.setId == set.id && activeInput.type == AdjustType.WEIGHT) {
                        activeInput.currentValue.ifEmpty { formatWeight(localWeight) }
                    } else formatWeight(localWeight)

                SwipeAdjustCell(
                    currentValue = localWeight,
                    displayValue = weightDisplay,
                    isActive = activeInput?.setId == set.id && activeInput.type == AdjustType.WEIGHT,
                    isCompleted = isCompleted,
                    modifier = Modifier.weight(0.35f),
                    step = 2.5,
                    targetValue = targetWeight,
                    onValueChange = { new -> isDragging = true; localWeight = new },
                    onCommit = { commitChanges() },
                    onTap = {
                        onCellTap(
                            exerciseId,
                            set.id,
                            AdjustType.WEIGHT,
                            formatWeight(localWeight)
                        )
                    }
                )

                VerticalGridDivider()

                // --- REPS ---
                val repsDisplay =
                    if (activeInput?.setId == set.id && activeInput.type == AdjustType.REPS) {
                        activeInput.currentValue.ifEmpty { localReps.toString() }
                    } else localReps.toString()

                SwipeAdjustCell(
                    currentValue = localReps.toDouble(),
                    displayValue = repsDisplay,
                    isActive = activeInput?.setId == set.id && activeInput.type == AdjustType.REPS,
                    isCompleted = isCompleted,
                    modifier = Modifier.weight(0.25f),
                    step = 1.0,
                    targetValue = targetReps?.toDouble(),
                    onValueChange = { new -> isDragging = true; localReps = new.toInt() },
                    onCommit = { commitChanges() },
                    onTap = { onCellTap(exerciseId, set.id, AdjustType.REPS, localReps.toString()) }
                )

                VerticalGridDivider()

                // --- RPE ---
                val rpeDisplay = when {
                    activeInput?.setId == set.id && activeInput.type == AdjustType.RPE -> {
                        activeInput.currentValue.ifEmpty { localRpe?.let { formatRpe(it) } ?: "-" }
                    }

                    else -> localRpe?.let { formatRpe(it) } ?: "-"
                }

                SwipeAdjustCell(
                    currentValue = localRpe?.toDouble() ?: 0.0,
                    displayValue = rpeDisplay,
                    isActive = activeInput?.setId == set.id && activeInput.type == AdjustType.RPE,
                    isCompleted = isCompleted,
                    modifier = Modifier.weight(0.25f),
                    step = 0.5,
                    targetValue = targetRpe?.toDouble(),
                    onValueChange = { new -> isDragging = true; localRpe = new.toFloat() },
                    onCommit = { commitChanges() },
                    onTap = {
                        onCellTap(
                            exerciseId,
                            set.id,
                            AdjustType.RPE,
                            localRpe?.let { formatRpe(it) } ?: "")
                    }
                )
            }
        }
    }
}
@Composable
fun SwipeAdjustCell(
    currentValue: Double,
    displayValue: String,
    isActive: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    step: Double = 1.0,
    targetValue: Double? = null,
    minValue: Double = 0.0,
    maxValue: Double = Double.MAX_VALUE,
    onValueChange: (Double) -> Unit,
    onCommit: () -> Unit,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    var rememberedValue by remember { mutableDoubleStateOf(currentValue) }

    var dragStartValue by remember { mutableDoubleStateOf(currentValue) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }

    val showPlaceholder = currentValue == 0.0 && targetValue != null && !isCompleted
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(currentValue) {
        if (!isDragging) rememberedValue = currentValue
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .background(if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
            // Samlet håndtering – undgår konflikt mellem to pointerInput-modifiers
            .pointerInput(isCompleted, isActive) {
                if (isCompleted) return@pointerInput

                // Tap-gesture med long press (virker altid på ikke-fuldførte celler)
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { onLongPress?.invoke() }
                )
            }
            .pointerInput(isActive, isCompleted) {
                // Vertikal drag KUN når cellen er aktiv (efter tap)
                if (isCompleted) return@pointerInput

                detectVerticalDragGestures(
                    onDragStart = {
                        dragStartValue = rememberedValue
                        totalDrag = 0f
                        lastStep = 0
                        isDragging = true
                    },
                    onVerticalDrag  = { change, dragAmount -> // 👇 ÆNDRET HER: onVerticalDrag i stedet for onDrag
                        change.consume()
                        totalDrag += dragAmount // 👇 ÆNDRET HER: Ingen .y, da dragAmount nu er en Float
                        val steps = (-totalDrag / dragStepThresholdPx).toInt()
                        val newValue = (dragStartValue + steps * step).coerceIn(minValue, maxValue)
                        if (steps != lastStep) {
                            lastStep = steps
                            rememberedValue = newValue
                            onValueChange(newValue)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragEnd = { isDragging = false; onCommit() },
                    onDragCancel = { isDragging = false; onCommit() }
                )
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (showPlaceholder) formatWeight(targetValue!!) else displayValue,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = if (showPlaceholder) FontWeight.Normal else FontWeight.Bold
                ),
                color = when {
                    showPlaceholder -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    isCompleted -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            if (isActive) {
                Box(
                    Modifier
                        .width(20.dp)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(1.dp))
                )
            }
        }
    }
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
    isToday: Boolean,
    activePeriodization: ProgramPeriodization?,
    onAdvanceWeek: () -> Unit,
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
                        Text(
                            "$it: +${
                                String.format(
                                    Locale.US,
                                    "%.1f",
                                    summary.topLiftDelta
                                )
                            } kg e1RM",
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
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, Int?) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // Optimerede domæne-skalaer for erfarne løftere
    var sleep by remember { mutableIntStateOf(3) }  // Skala: 1-5
    var stress by remember { mutableIntStateOf(3) } // Skala: 1-5
    var rpe by remember { mutableIntStateOf(8) }    // Skala: 6-10
    var showCancelDialog by remember { mutableStateOf(false) }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Discard survey?") },
            text = { Text("Your answers will be lost and the workout will remain active.") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelDialog = false
                    onDismiss()
                }) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep editing") }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = { /* bevidst tom – kun Cancel kan lukke */ },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "SESSION METRICS",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(24.dp))

            SegmentedGridRow(
                label = "Sleep Quality",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = sleep,
                onValueChange = { sleep = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                criticalCondition = { it <= 2 } // Rød hvis dårlig søvn
            )

            SegmentedGridRow(
                label = "Life Stress",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = stress,
                onValueChange = { stress = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                criticalCondition = { it >= 4 } // Rød hvis høj stress
            )

            SegmentedGridRow(
                label = "Session RPE",
                options = listOf(6, 7, 8, 9, 10),
                selectedValue = rpe,
                onValueChange = { rpe = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                criticalCondition = { it >= 9 } // Rød hvis RPE er 9 eller 10
            )

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = { onSubmit(sleep, stress, rpe) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("SAVE & FINISH", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showCancelDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SegmentedGridRow(
    label: String,
    options: List<Int>,
    selectedValue: Int,
    onValueChange: (Int) -> Unit,
    criticalCondition: (Int) -> Boolean = { false }
) {
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp) // Touch target sikret
                .border(1.dp, outlineColor, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = selectedValue == option
                val isCritical = criticalCondition(option)

                // Baggrund og tekstfarve baseret på domæne-logik (fatigue warning)
                val bgColor = when {
                    isSelected && isCritical -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    else -> Color.Transparent
                }

                val textColor = when {
                    isSelected && isCritical -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(bgColor)
                        .clickable { onValueChange(option) }
                        .drawBehind {
                            // Tegn vertical dividers imellem celler, ligesom i et grid
                            if (index < options.size - 1) {
                                drawLine(
                                    color = outlineColor,
                                    start = Offset(size.width, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.toString(),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                        ),
                        color = textColor
                    )
                }
            }
        }
    }
}



@Composable
fun VerticalGridDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    )
}

// 🆕 RENSEDE HJÆLPEFUNKTIONER (Kun ét sæt i bunden af filen)
private fun formatRpe(rpe: Float): String =
    if (rpe % 1.0f == 0.0f) rpe.toInt().toString() else "%.1f".format(Locale.US, rpe)

private fun formatWeight(weight: Double): String =
    if (weight % 1.0 == 0.0) weight.toInt().toString() else weight.toString()

private fun formatDisplayValue(value: Double, step: Double): String =
    if (step >= 1.0) value.toInt().toString() else "%.1f".format(Locale.US, value)