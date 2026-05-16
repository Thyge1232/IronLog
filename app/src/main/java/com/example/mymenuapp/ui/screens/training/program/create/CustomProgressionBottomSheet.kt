package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomProgressionBottomSheet(
    jsonParser: Json,
    initialJson: String?,
    slot: ExerciseSlotDraft,
    onDismiss: () -> Unit,
    onSave: (newJson: String, newRpe: String) -> Unit
) {
    fun defaultStrategy() = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )

    var strategy by remember {
        mutableStateOf(
            if (initialJson.isNullOrEmpty()) {
                ProgressionStrategy.RpeAuto(
                    targetRpe = slot.rpe.toFloatOrNull() ?: 9.0f,
                    targetReps = slot.reps.toIntOrNull() ?: 8,
                    backoffPercentage = 0.85f,
                    backoffSetCount = 2,
                    smallestIncrementKg = 2.5f
                )
            } else {
                try {
                    jsonParser.decodeFromString<ProgressionStrategy>(initialJson) as? ProgressionStrategy.RpeAuto
                        ?: defaultStrategy()
                } catch (e: Exception) {
                    defaultStrategy()
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                "Custom Progression",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text("Target RPE", style = MaterialTheme.typography.labelSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(listOf(7.0f, 7.5f, 8.0f, 8.5f, 9.0f, 9.5f)) { rpe ->
                    FilterChip(
                        selected = strategy.targetRpe == rpe,
                        onClick = { strategy = strategy.copy(targetRpe = rpe) },
                        label = { Text("%.1f".format(rpe)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Target Reps", style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        strategy = strategy.copy(
                            targetReps = (strategy.targetReps - 1).coerceAtLeast(1) // ✅ FIX
                        )
                    }
                ) { Icon(Icons.Default.Remove, null) } // ✅ FIX
                Text(strategy.targetReps.toString(), style = MaterialTheme.typography.bodyLarge)
                IconButton(
                    onClick = {
                        strategy = strategy.copy(targetReps = strategy.targetReps + 1)
                    }
                ) { Icon(Icons.Default.Add, null) }
            }
            Spacer(modifier = Modifier.height(16.dp))

            Text("Backoff %", style = MaterialTheme.typography.labelSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(listOf(0.80f, 0.85f, 0.90f)) { pct ->
                    FilterChip(
                        selected = strategy.backoffPercentage == pct,
                        onClick = { strategy = strategy.copy(backoffPercentage = pct) },
                        label = { Text("-${((1 - pct) * 100).toInt()}%") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Backoff Sets", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        strategy = strategy.copy(backoffSetCount = (strategy.backoffSetCount - 1).coerceAtLeast(0))
                    }
                ) { Icon(Icons.Default.Remove, null) }
                Text(strategy.backoffSetCount.toString(), style = MaterialTheme.typography.bodyLarge)
                IconButton(
                    onClick = {
                        strategy = strategy.copy(backoffSetCount = (strategy.backoffSetCount + 1).coerceAtMost(5))
                    }
                ) { Icon(Icons.Default.Add, null) }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val newJson = jsonParser.encodeToString<ProgressionStrategy>(strategy) // ✅ RETTET
                    onSave(newJson, strategy.targetRpe.toString())
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply Custom Strategy")
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}