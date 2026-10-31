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
import com.composables.icons.lucide.AlertTriangle
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.CardShadowElevation
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

val brandPresets = listOf(
    "Hammer Strength", "Watson", "Gym80",
    "Technogym", "Matrix", "Eleiko",
    "Nautilus", "Life Fitness", "Precor", "Cybex"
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
    // Hint only once the form is known: an existing exercise is briefly blank while it loads.
    val showRequirement = formIncomplete && !uiState.isLoading
    val canDelete = !uiState.isLoading && exerciseId != -1L

    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            haptic.perform(TouchRole.COMMIT)
            onSaved(uiState.name.trim().ifBlank { "Exercise" })
        }
    }
    LaunchedEffect(uiState.isDeleted) {
        if (!uiState.isDeleted) return@LaunchedEffect
        // Sletningen er gennemført: tilbage med det samme; biblioteket viser rækken som slettet.
        haptic.perform(TouchRole.COMMIT)
        onBack()
    }
    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        // Consumed before the snackbar, so a recreate does not replay an error already shown.
        viewModel.consumeError()
        // Egen scope: consumeError skifter key og canceller effekten, ellers forsvandt snackbaren straks.
        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
    }
    LaunchedEffect(uiState.noticeMessage) {
        val message = uiState.noticeMessage ?: return@LaunchedEffect
        // Consumed before the snackbar: a recreate must not replay a notice already shown.
        viewModel.consumeNotice()
        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
    }

    BackHandler(enabled = uiState.isDirty) { viewModel.requestDiscard() }

    if (uiState.showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "You have unsaved changes. Are you sure you want to leave?",
            confirmLabel = "Discard",
            icon = Lucide.AlertTriangle,
            onConfirm = { viewModel.confirmDiscard(); onBack() },
            onDismiss = {
                haptic.perform(TouchRole.TICK)
                viewModel.cancelDiscard()
            },
            dismissLabel = "Keep editing"
        )
    }

    if (uiState.showDeleteDialog) {
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = deleteDialogBody(uiState.name, uiState.deleteUsageCount),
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

    if (uiState.showBrandChangeDialog) {
        val changeKind = when {
            uiState.equipment != uiState.originalEquipment -> "equipment"
            uiState.brand.trim() != uiState.originalBrand -> "brand"
            else -> "name"
        }
        IronLogConfirmDialog(
            title = "Change $changeKind?",
            body = "This exercise has logged sets. Update existing keeps them on this exercise; " +
                "Save as new leaves them on the old one.",
            confirmLabel = "Update existing",
            destructive = false,
            onConfirm = { viewModel.saveExercise(renameConfirmed = true) },
            onDismiss = { viewModel.saveExercise(asNew = true) },
            dismissLabel = "Save as new",
            onDismissRequest = { viewModel.dismissBrandChange() }
        )
    }

    if (uiState.pendingDuplicateId != null) {
        IronLogConfirmDialog(
            title = "Exercise already exists",
            body = "An exercise with this name, equipment and brand already exists. " +
                "Update that one instead of creating a duplicate?",
            confirmLabel = "Update existing",
            destructive = false,
            onConfirm = { viewModel.updateExistingDuplicate() },
            onDismiss = { viewModel.dismissDuplicate() },
            dismissLabel = "Cancel"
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
                                        fontWeight = FontWeight(650)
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
                // Save-knappen ligger over IME uden layout-hop i baren.
                modifier = Modifier.imePadding().footerTopEdge()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(BottomBarPadding)
                ) {
                    AnimatedVisibility(visible = showRequirement) {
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
                        enabled = !uiState.isSaving && !formIncomplete && uiState.isDirty,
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
                                fontWeight = FontWeight(650)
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
                        .padding(innerPadding)
                        .scrollAwareFadeEdgesVertical(
                            color = MaterialTheme.colorScheme.background,
                            canScrollUp = listState.canScrollBackward,
                            canScrollDown = listState.canScrollForward
                        ),
                    contentPadding = PaddingValues(
                        start = ScreenPadding,
                        top = 16.dp,
                        end = ScreenPadding,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "identity_and_equipment") {
                        FormSection(title = "Identity & Equipment") {
                            IronLogTextField(
                                value = uiState.name,
                                onValueChange = viewModel::updateName,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Name *") },
                                placeholder = { Text("e.g. Incline Smith Press") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Equipment (optional)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EquipmentType.entries.forEach { equip ->
                                    IronLogFilterChip(
                                        selected = uiState.equipment == equip,
                                        onClick = { viewModel.setEquipment(equip) },
                                        label = { Text(equip.displayName()) }
                                    )
                                }
                            }

                            // #10: brand findes kun på Machine/Cable; vægttrinnet vises for alt undtagen bodyweight.
                            val showsBrand = uiState.equipment == EquipmentType.MACHINE ||
                                    uiState.equipment == EquipmentType.CABLE
                            if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                                Spacer(Modifier.height(16.dp))
                                val incrementDefault = uiState.originalPreferredIncrementKg
                                val incrementOverridden =
                                    kotlin.math.abs(uiState.preferredIncrementKg - incrementDefault) > 0.001f
                                val defaultLabel =
                                    "${uiState.equipment?.displayName() ?: "Equipment"} default"

                                if (showsBrand) {
                                    Text(
                                        text = "Brand",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    BrandSelector(
                                        selectedBrand = uiState.brand,
                                        onPick = { viewModel.setBrand(it) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(16.dp))
                                }
                                Text(
                                    text = "Weight step",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                IncrementSelector(
                                    value = uiState.preferredIncrementKg,
                                    onValueChange = viewModel::setPreferredIncrement
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (incrementOverridden) {
                                        "$defaultLabel ${fmtInc(incrementDefault)}\u00A0kg · Override ${
                                            fmtInc(uiState.preferredIncrementKg)
                                        }\u00A0kg"
                                    } else {
                                        "$defaultLabel ${fmtInc(incrementDefault)}\u00A0kg"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item(key = "muscles_and_progression") {
                        FormSection(title = "Muscles & Progression") {
                            MuscleGroupSubSection(
                                title = "Primary muscles *",
                                hint = "Up to 2.",
                                selected = (listOfNotNull(uiState.primaryMuscle) + uiState.extraPrimaryMuscles).toSet(),
                                full = uiState.extraPrimaryMuscles.isNotEmpty(),
                                onToggle = viewModel::togglePrimary
                            )
                            Spacer(Modifier.height(16.dp))
                            MuscleGroupSubSection(
                                title = "Secondary muscles",
                                hint = "Up to 2, optional.",
                                selected = uiState.secondaryMuscles,
                                full = uiState.secondaryMuscles.size >= MAX_MUSCLES_PER_ROW,
                                onToggle = viewModel::toggleSecondary
                            )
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
                    text = brandDisplayName(selectedBrand).ifBlank { "No brand" },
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
                        closeContentDescription = "Close brand picker"
                    ) {
                        Text(text = "Choose brand", modifier = Modifier.weight(1f))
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
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "no_brand") {
                            val isNonePicked = selectedBrand.isBlank()
                            IronLogSelectableRow(
                                selected = isNonePicked,
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onPick("")
                                    sheetExpanded = false
                                }
                            ) { Text(text = "No brand") }
                        }

                        items(brandPresets, key = { it }) { brand ->
                            val isPicked = brandDisplayName(brand).equals(brandDisplayName(selectedBrand), ignoreCase = true)
                            IronLogSelectableRow(
                                selected = isPicked,
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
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
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = CardDefaultBorder,
        shadowElevation = CardShadowElevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleGroupSubSection(
    title: String,
    hint: String,
    selected: Set<MuscleGroup>,
    full: Boolean,
    onToggle: (MuscleGroup) -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = hint,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MuscleGroup.entries.forEach { muscle ->
            val isSelected = muscle in selected
            IronLogFilterChip(
                selected = isSelected,
                onClick = { onToggle(muscle) },
                enabled = isSelected || !full,
                label = { Text(muscle.displayName()) }
            )
        }
    }
}
