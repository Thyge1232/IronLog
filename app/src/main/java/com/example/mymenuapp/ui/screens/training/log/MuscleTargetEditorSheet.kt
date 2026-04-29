// ui/screens/training/log/MuscleTargetEditorSheet.kt
package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleTargetEditorSheet(
    currentBaselines: Map<MuscleGroup, Int>,    // Ny: gemte baseline værdier
    effectiveTargets: Map<MuscleGroup, Int>,    // Ny: de beregnede mål (read-only)
    activeBlock: BlockType?,                    // Ny: aktuel blok
    onDismiss: () -> Unit,
    onSaveTargets: (Map<MuscleGroup, Int>) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // Local state holder baselines (redigerbare)
    val targetsState = remember {
        mutableStateMapOf<MuscleGroup, Int>().apply {
            MuscleGroup.entries.forEach { muscle ->
                this[muscle] = currentBaselines[muscle] ?: getDefaultTarget(muscle)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Weekly Hard Set Targets",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (activeBlock != null) {
                        Text(
                            "Block: ${activeBlock.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                TextButton(
                    onClick = {
                        MuscleGroup.entries.forEach { muscle ->
                            targetsState[muscle] = getDefaultTarget(muscle)
                        }
                    }
                ) {
                    Text("Reset All")
                }
            }

            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(MuscleGroup.entries) { muscle ->
                    val baseline = targetsState[muscle] ?: getDefaultTarget(muscle)
                    val effective = effectiveTargets[muscle] ?: baseline

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = muscle.name.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            // Vis baseline og pil til effektivt mål hvis de afviger
                            if (activeBlock != null && baseline != effective) {
                                Text(
                                    text = "Baseline: $baseline → $effective in ${activeBlock.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Text(
                                    text = "Current target: $baseline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    targetsState[muscle] = (baseline - 1).coerceAtLeast(2)  // minimum 2
                                }
                            ) {
                                Text("−", fontSize = 28.sp)
                            }

                            Text(
                                text = baseline.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            IconButton(
                                onClick = {
                                    targetsState[muscle] = (baseline + 1).coerceAtMost(36)
                                }
                            ) {
                                Text("+", fontSize = 28.sp)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSaveTargets(targetsState.toMap())   // Gemmer baseline
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save All")
                }
            }
        }
    }
}