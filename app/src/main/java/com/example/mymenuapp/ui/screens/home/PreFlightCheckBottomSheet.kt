package com.example.mymenuapp.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreFlightCheckBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (sleep: Int, stress: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var sleep by remember { mutableIntStateOf(7) }
    var stress by remember { mutableIntStateOf(3) }
    var sleepTouched by remember { mutableStateOf(false) }
    var stressTouched by remember { mutableStateOf(false) }

    LaunchedEffect(sleepTouched, stressTouched) {
        if (sleepTouched && stressTouched) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(400)
            onSubmit(sleep, stress)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "🛫 PRE-FLIGHT CHECK", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            Text(
                text = "Auto-regulates daily loads based on readiness.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            RatingSelector(
                label = "Sleep Quality",
                value = sleep,
                onValueChange = {
                    sleep = it
                    sleepTouched = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                emojis = mapOf(1 to "😫", 3 to "🥱", 5 to "😐", 7 to "🙂", 9 to "🤩")
            )

            RatingSelector(
                label = "Life Stress",
                value = stress,
                onValueChange = {
                    stress = it
                    stressTouched = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                emojis = mapOf(1 to "🧘", 3 to "😌", 5 to "😐", 7 to "😰", 9 to "🤯")
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) {
                    Text("SKIP", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { onSubmit(sleep, stress) }, shape = MaterialTheme.shapes.small) {
                    Text("START WORKOUT", fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RatingSelector(label: String, value: Int, onValueChange: (Int) -> Unit, emojis: Map<Int, String>) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(1, 3, 5, 7, 9).forEach { option ->
                val isSelected = value == option
                Surface(
                    onClick = { onValueChange(option) },
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(52.dp),
                    border = if (!isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(text = emojis[option] ?: "", fontSize = 20.sp)
                        Text(text = option.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}