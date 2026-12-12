package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ListFilter
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.screens.training.exercises.library.brandDisplayName
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.equipmentFullName
import com.example.mymenuapp.ui.theme.SecondaryActionHeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiExportExercisePickerSheet(
    uiState: AiExportUiState,
    onSearch: (String) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onSelectActive: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val selectedCount = uiState.config.strengthTrendExerciseIds.size
    var confirmClearAll by rememberSaveable { mutableStateOf(false) }
    val activeLoggedCount = remember(uiState.availableExercises) {
        uiState.availableExercises.count { it.sessionCount > 0 }
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.ListFilter,
                closeContentDescription = "Close trend exercises"
            ) {
                Text(
                    text = "Trend exercises",
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = if (selectedCount > 0) "Done · $selectedCount" else "Done",
                onPrimaryClick = onDismiss
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IronLogSheetSearchField(
                    value = uiState.exerciseSearchQuery,
                    onValueChange = onSearch,
                    placeholder = "Search exercises"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onSelectActive,
                        enabled = activeLoggedCount > 0,
                        modifier = Modifier.heightIn(min = SecondaryActionHeight),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Select logged ($activeLoggedCount)", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = { confirmClearAll = true },
                        enabled = selectedCount > 0,
                        modifier = Modifier.heightIn(min = SecondaryActionHeight),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Clear all", style = MaterialTheme.typography.labelLarge)
                    }
                }

                val filtered = remember(uiState.availableExercises, uiState.exerciseSearchQuery) {
                    uiState.availableExercises.filter {
                        it.name.contains(uiState.exerciseSearchQuery, ignoreCase = true)
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.exerciseSearchQuery.isBlank()) "No exercises in this period"
                            else "No match for \"${uiState.exerciseSearchQuery}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.65f).dp
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = maxListHeight)
                    ) {
                        items(filtered, key = { it.id }) { ex ->
                            val isSelected = ex.id in uiState.config.strengthTrendExerciseIds
                            val usage = when (ex.sessionCount) { 0 -> null; 1 -> "1 session"; else -> "${ex.sessionCount} sessions" }
                            IronLogSelectableRow(
                                selected = isSelected,
                                onClick = { onToggle(ex.id, !isSelected) },
                                role = Role.Checkbox,
                                leading = { PickerSelectionCircle(selected = isSelected) },
                                showTrailingCheck = false,
                                supportingText = listOfNotNull(ex.equipment?.let(::equipmentFullName), brandDisplayName(ex.brand).takeIf { it.isNotBlank() }, usage)
                                    .joinToString(" · ").ifEmpty { null }
                            ) {
                                Text(text = ex.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
    }

    if (confirmClearAll) {
        IronLogConfirmDialog(
            title = "Clear all selected exercises?",
            body = "The selected exercises are removed from the export.",
            confirmLabel = "Clear",
            onConfirm = {
                confirmClearAll = false
                onClearAll()
            },
            onDismiss = { confirmClearAll = false },
            destructive = true
        )
    }
}

internal const val AiPickerSelectionIndicatorTag = "ai-picker-selection-indicator"

@Composable
private fun PickerSelectionCircle(selected: Boolean) {
    if (selected) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .testTag(AiPickerSelectionIndicatorTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .testTag(AiPickerSelectionIndicatorTag)
        )
    }
}
