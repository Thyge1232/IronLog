package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IncrementSelector
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.PickerRowShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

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
    var showDeleteMenu by remember { mutableStateOf(false) }
    val formIncomplete = uiState.name.isBlank() || uiState.primaryMuscle == null
    val canDelete = exerciseId != -1L && uiState.originalIsCustom

    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            haptic.perform(TouchRole.COMMIT)
            onSaved(uiState.name.trim().ifBlank { "Exercise" })
        }
    }
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onBack()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    BackHandler(enabled = uiState.isDirty) { viewModel.requestDiscard() }

    if (uiState.showDiscardDialog) {
        // emphasiseDismiss: the only dialog in the app that keeps the stronger affordance on the safe choice.
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "You have unsaved changes. Are you sure you want to leave?",
            confirmLabel = "Discard",
            onConfirm = { viewModel.confirmDiscard(); onBack() },
            onDismiss = {
                haptic.perform(TouchRole.TICK)
                viewModel.cancelDiscard()
            },
            dismissLabel = "Keep editing",
            emphasiseDismiss = true
        )
    }

    if (uiState.showDeleteDialog) {
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = "Are you sure you want to delete '${uiState.name}'? This cannot be undone.",
            confirmLabel = "Delete",
            icon = Lucide.Trash2,
            onConfirm = { viewModel.confirmDelete() },
            onDismiss = {
                haptic.perform(TouchRole.TICK)
                viewModel.dismissDelete()
            },
            destructive = true
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (uiState.isDirty) viewModel.requestDiscard() else onBack() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Lucide.X,
                        contentDescription = "Close exercise",
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = if (exerciseId == -1L) "New exercise" else "Edit exercise",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                if (canDelete) {
                    Box {
                        IconButton(
                            onClick = { showDeleteMenu = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IronLogOverflowMenu(
                            expanded = showDeleteMenu,
                            onDismissRequest = { showDeleteMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Delete exercise",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Lucide.Trash2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showDeleteMenu = false
                                    haptic.perform(TouchRole.TICK)
                                    viewModel.requestDelete()
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                // A#8: SAVE over IME; ingen layout-hop i baren
                modifier = Modifier.imePadding().footerTopEdge()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(BottomBarPadding)
                ) {
                    AnimatedVisibility(visible = formIncomplete) {
                        Text(
                            text = "Name and primary muscle are required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                        )
                    }
                    IronLogPrimaryButton(
                        onClick = {
                            val success = viewModel.saveExercise()
                            if (!success) {
                                haptic.perform(TouchRole.REJECT)
                                coroutineScope.launch { listState.animateScrollToItem(0) }
                            }
                        },
                        enabled = !uiState.isSaving && !formIncomplete,
                        shape = PillShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Save exercise",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingArea(modifier = Modifier.fillMaxSize(), label = "Loading exercise")
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = ScreenPadding,
                        top = 16.dp,
                        end = ScreenPadding,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    item(key = "name") {
                        val isError = uiState.showValidationErrors && uiState.name.isBlank()
                        IronLogTextField(
                            value = uiState.name,
                            onValueChange = viewModel::updateName,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Name *") },
                            isError = isError,
                            placeholder = { Text("e.g. Incline Smith Press") },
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

                    item(key = "equipment") {
                        FormSection(title = "Equipment (optional)") {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EquipmentType.entries.forEach { equip ->
                                    IronLogFilterChip(
                                        selected = uiState.equipment == equip,
                                        onClick = {
                                            haptic.perform(TouchRole.TICK)
                                            viewModel.setEquipment(equip)
                                        },
                                        label = { Text(equip.displayName()) }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                        item(key = "brand_increment") {
                            val incrementDefault = uiState.originalPreferredIncrementKg
                            val incrementOverridden =
                                kotlin.math.abs(uiState.preferredIncrementKg - incrementDefault) > 0.001f
                            val defaultLabel =
                                if (uiState.brand.isBlank()) "Default" else "Brand default"
                            FormSection(title = "Brand & increment (optional)") {
                                BrandSelector(
                                    selectedBrand = uiState.brand,
                                    onPick = {
                                        haptic.perform(TouchRole.TICK)
                                        viewModel.setBrand(it)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = "Weight step",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                IncrementSelector(
                                    value = uiState.preferredIncrementKg,
                                    onValueChange = viewModel::setPreferredIncrement
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (incrementOverridden) {
                                        "$defaultLabel ${fmtInc(incrementDefault)} kg · Override ${
                                            fmtInc(uiState.preferredIncrementKg)
                                        } kg"
                                    } else {
                                        "$defaultLabel ${fmtInc(incrementDefault)} kg"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item(key = "muscles") {
                        val isError = uiState.showValidationErrors && uiState.primaryMuscle == null
                        FormSection(title = "Target muscles *") {
                            Text(
                                text = "Tap to select your primary muscle. Tap up to 2 more for secondary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MuscleGroup.entries.forEach { muscle ->
                                    val isPrimary = uiState.primaryMuscle == muscle
                                    val isSecondary = uiState.secondaryMuscles.contains(muscle)
                                    val isSelected = isPrimary || isSecondary

                                    IronLogFilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            haptic.perform(TouchRole.TICK)
                                            viewModel.toggleMuscle(muscle)
                                        },
                                        modifier = Modifier.semantics {
                                            stateDescription = when {
                                                isPrimary -> "Primary muscle"
                                                isSecondary -> "Secondary muscle"
                                                else -> "Not selected"
                                            }
                                        },
                                        label = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(muscle.displayName())
                                                if (isPrimary) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Primary",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                } else if (isSecondary) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Secondary",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            if (isError) {
                                Text(
                                    "Select at least one primary muscle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun BrandSelector(
        selectedBrand: String,
        onPick: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        var sheetExpanded by remember { mutableStateOf(false) }
        val haptic = LocalHapticFeedback.current

        Surface(
            onClick = {
                haptic.perform(TouchRole.TICK)
                sheetExpanded = true
            },
            shape = PickerRowShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedBrand.ifBlank { "Standard / custom" },
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (sheetExpanded) {
            IronLogBottomSheet(
                onDismissRequest = { sheetExpanded = false },
                header = {
                    IronLogSheetHeader(
                        onClose = { sheetExpanded = false },
                        icon = Lucide.Tag,
                        closeContentDescription = "Close brand picker"
                    ) {
                        Text(text = "Brand", modifier = Modifier.weight(1f))
                    }
                }
            ) {
                Spacer(Modifier.height(12.dp))
                IronLogTextField(
                    value = selectedBrand,
                    onValueChange = onPick,
                    placeholder = { Text("Custom brand name...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                IronLogSheetSection(title = null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isNonePicked = selectedBrand.isBlank()
                        IronLogSelectableRow(
                            selected = isNonePicked,
                            onClick = {
                                onPick("")
                                sheetExpanded = false
                            }
                        ) { Text(text = "Standard / custom") }

                        brandPresets.forEach { brand ->
                            val isPicked = brand.equals(selectedBrand, ignoreCase = true)
                            IronLogSelectableRow(
                                selected = isPicked,
                                onClick = {
                                    onPick(brand)
                                    sheetExpanded = false
                                }
                            ) { Text(text = brand) }
                        }
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(8.dp))
            }
        }
    }

@Composable
private fun FormSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}
