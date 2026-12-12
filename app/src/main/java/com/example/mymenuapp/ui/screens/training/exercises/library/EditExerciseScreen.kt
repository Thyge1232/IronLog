package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.findNavController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogScreenHeader
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IncrementSelector
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.DialogContainer
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.GroupShape
import com.example.mymenuapp.ui.theme.PickerRowShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Trash2
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

val brandPresets = listOf(
    "Hammer Strength", "Watson", "Gym80",
    "Technogym", "Matrix", "Eleiko",
    "Nautilus", "Life Fitness", "Precor", "Cybex"
).toImmutableList()

private val BAR_WEIGHT_PRESETS = listOf(10, 12, 15, 20, 25)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditExerciseScreen(
    exerciseId: Long,
    onBack: () -> Unit,
    onSaved: (name: String) -> Unit,
    navController: NavController? = null,
    viewModel: EditExerciseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    val currentOnBack by rememberUpdatedState(onBack)
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var showDeleteMenu by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    val formIncomplete = uiState.name.isBlank() || uiState.primaryMuscle == null
    // Hint only once the form is known: an existing exercise is briefly blank while it loads.
    val showRequirement = formIncomplete && !uiState.isLoading
    val canDelete = !uiState.isLoading && exerciseId != -1L

    val view = LocalView.current
    val effectiveNavController = navController ?: remember(view) {
        try {
            view.findNavController()
        } catch (_: Exception) {
            null
        }
    }

    LaunchedEffect(exerciseId) { viewModel.loadExercise(exerciseId) }
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            uiState.savedExerciseId?.let { savedId ->
                effectiveNavController?.previousBackStackEntry?.savedStateHandle?.set("created_exercise_id", savedId)
            }
            haptic.perform(TouchRole.COMMIT)
            onSaved(uiState.name.trim().ifBlank { "Exercise" })
        }
    }
    LaunchedEffect(uiState.deletedExercise) {
        val deleted = uiState.deletedExercise ?: return@LaunchedEffect
        haptic.perform(TouchRole.COMMIT)
        val libraryEntry = effectiveNavController
            ?.takeIf { it.previousIsExerciseLibrary() }
            ?.previousBackStackEntry
        if (libraryEntry != null) {
            // Biblioteket bagved bærer Undo-snackbaren efter pop (#125.3).
            libraryEntry.savedStateHandle["deleted_exercise_id"] = deleted.id
            libraryEntry.savedStateHandle["deleted_exercise_name"] = deleted.name
            onBack()
        } else {
            // Uden et bibliotek bagved bærer editoren selv Undo, så sletningen ikke står uden fortrydelse.
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "${deleted.name} removed",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoDelete()
                } else {
                    viewModel.consumeDeleted()
                    currentOnBack()
                }
            }
        }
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
            body = "Unsaved changes are lost.",
            confirmLabel = "Discard",
            icon = Lucide.TriangleAlert,
            onConfirm = { viewModel.confirmDiscard(); onBack() },
            onDismiss = {
                haptic.perform(TouchRole.TICK)
                viewModel.cancelDiscard()
            },
            dismissLabel = "Keep editing"
        )
    }

    if (uiState.showBrandChangeDialog) {
        val changeKind = when {
            uiState.equipment != uiState.originalEquipment -> "equipment"
            uiState.brand.trim() != uiState.originalBrand -> "brand"
            else -> "name"
        }
        val setHistoryCopy = when {
            uiState.loggedSetCount == 1 -> "This exercise has 1 logged set. Update existing keeps it on this exercise; " +
                "Save as new leaves it on the old one."
            uiState.loggedSetCount > 1 -> "This exercise has ${uiState.loggedSetCount} logged sets. " +
                "Update existing keeps them on this exercise; Save as new leaves them on the old one."
            else -> "This exercise has logged sets. Update existing keeps them on this exercise; " +
                "Save as new leaves them on the old one."
        }
        // Tre synlige valg: "Save as new" må ikke være den skjulte dismiss (UX-026).
        BrandChangeDialog(
            title = "Change $changeKind?",
            body = setHistoryCopy,
            onUpdateExisting = { viewModel.saveExercise(renameConfirmed = true) },
            onSaveAsNew = { viewModel.saveExercise(asNew = true) },
            onCancel = { viewModel.dismissBrandChange() }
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

    if (showDeleteConfirm) {
        val usageLine = when (uiState.usageCount) {
            0 -> "Not used in any programs."
            1 -> "Used in 1 program."
            else -> "Used in ${uiState.usageCount} programs."
        }
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = "$usageLine Existing workouts and history are preserved — it will be hidden from your library.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            icon = Lucide.Trash2,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteExercise()
            },
            onDismiss = {
                haptic.perform(TouchRole.TICK)
                showDeleteConfirm = false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { IronLogSnackbarHost(snackbarHostState) },
        topBar = {
            IronLogScreenHeader(
                title = if (exerciseId == -1L) "New exercise" else "Edit exercise",
                compact = true,
                onBack = {
                    dismissKeyboard()
                    if (uiState.isDirty) viewModel.requestDiscard() else onBack()
                },
                actions = {
                    if (canDelete) {
                        Box {
                            IconButton(
                                onClick = { showDeleteMenu = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.EllipsisVertical,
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
                                        dismissKeyboard()
                                        haptic.perform(TouchRole.TICK)
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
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
                                coroutineScope.launch { scrollState.animateScrollTo(0) }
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
                                Lucide.Check,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .scrollAwareFadeEdgesVertical(
                        color = MaterialTheme.colorScheme.background,
                        canScrollUp = { scrollState.canScrollBackward },
                        canScrollDown = { scrollState.canScrollForward }
                    )
                    .verticalScroll(scrollState)
                    .padding(
                        start = ScreenPadding,
                        top = 16.dp,
                        end = ScreenPadding,
                        bottom = 32.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                IronLogTextField(
                    value = uiState.name,
                    onValueChange = viewModel::updateName,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name *") },
                    placeholder = { Text("e.g. Incline Smith Press") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                FormSection(title = "Equipment (optional)") {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EquipmentType.entries.forEach { equip ->
                            EditorChip(
                                selected = uiState.equipment == equip,
                                onClick = {
                                    dismissKeyboard()
                                    viewModel.setEquipment(equip)
                                },
                                label = equip.displayName()
                            )
                        }
                    }
                }

                // #10: brand findes kun på Machine/Cable; vægttrinnet vises for alt undtagen bodyweight.
                val showsBrand = uiState.equipment == EquipmentType.MACHINE ||
                    uiState.equipment == EquipmentType.CABLE
                if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                    if (showsBrand) {
                        FormSection(title = "Brand") {
                            BrandSelector(
                                selectedBrand = uiState.brand,
                                dbBrands = uiState.availableBrands,
                                onOpen = dismissKeyboard,
                                onPick = viewModel::setBrand,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (uiState.equipment == EquipmentType.BARBELL) {
                        FormSection(title = "Bar weight (kg)") {
                            val parsedBarWeight = uiState.startingWeightKg.toFloatOrNull()
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BAR_WEIGHT_PRESETS.forEach { preset ->
                                    val selected = parsedBarWeight != null &&
                                        kotlin.math.abs(parsedBarWeight - preset.toFloat()) < 0.01f
                                    EditorChip(
                                        selected = selected,
                                        onClick = {
                                            dismissKeyboard()
                                            viewModel.setStartingWeight(preset.toString())
                                        },
                                        label = preset.toString()
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            IronLogTextField(
                                value = uiState.startingWeightKg,
                                onValueChange = viewModel::setStartingWeight,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("20 kg") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Used for barbell plate math (defaults to 20 kg).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (uiState.equipment == EquipmentType.MACHINE) {
                        FormSection(title = "Starting weight (optional)") {
                            IronLogTextField(
                                value = uiState.startingWeightKg,
                                onValueChange = viewModel::setStartingWeight,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("0 kg") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                            Spacer(Modifier.height(4.dp))
                            // Forklaringen stod kun som placeholder og forsvandt ved første tast (UI-011).
                            Text(
                                text = "Enter sled or base weight for plate math.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val incrementDefault = uiState.originalPreferredIncrementKg
                    val incrementOverridden =
                        kotlin.math.abs(uiState.preferredIncrementKg - incrementDefault) > 0.001f
                    val defaultLabel =
                        "${uiState.equipment?.displayName() ?: "Equipment"} default"
                    FormSection(title = "Weight step") {
                        IncrementSelector(
                            value = uiState.preferredIncrementKg,
                            onValueChange = {
                                dismissKeyboard()
                                viewModel.setPreferredIncrement(it)
                            }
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

                MuscleRow(
                    title = "Primary muscles *",
                    hint = "Up to 2.",
                    selected = (listOfNotNull(uiState.primaryMuscle) + uiState.extraPrimaryMuscles).toSet(),
                    full = uiState.extraPrimaryMuscles.isNotEmpty(),
                    onToggle = {
                        dismissKeyboard()
                        viewModel.togglePrimary(it)
                    }
                )
                ExpandableSecondaryMuscles(
                    selected = uiState.secondaryMuscles,
                    full = uiState.secondaryMuscles.size >= MAX_MUSCLES_PER_ROW,
                    onHeaderClick = dismissKeyboard,
                    onToggle = {
                        dismissKeyboard()
                        viewModel.toggleSecondary(it)
                    }
                )
            }
        }
    }
}

/** Sandt når editoren blev åbnet fra biblioteket, som så kan vise Undo efter pop (DS-012). */
private fun NavController.previousIsExerciseLibrary(): Boolean =
    previousBackStackEntry?.destination?.hasRoute(Screen.ExerciseLibrary::class) == true

/** Bekræftelse før et navn-/udstyrs-/brandskift på en øvelse med historik; tre valg, ingen skjult handling. */
@Composable
private fun BrandChangeDialog(
    title: String,
    body: String,
    onUpdateExisting: () -> Unit,
    onSaveAsNew: () -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onCancel,
        shape = DialogShape,
        containerColor = DialogContainer,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight(650),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = { Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogPrimaryButton(
                    text = "Update existing",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onUpdateExisting()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )
                IronLogSecondaryButton(
                    text = "Save as new",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSaveAsNew()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onCancel()
                    },
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SecondaryActionHeight)
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrandSelector(
    selectedBrand: String,
    dbBrands: List<String>,
    onOpen: () -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sheetExpanded by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            onOpen()
            haptic.perform(TouchRole.TICK)
            sheetExpanded = true
        },
        shape = PickerRowShape,
        color = CardContainer,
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
                Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }

    if (sheetExpanded) {
        BrandNamePickerSheet(
            selectedBrand = selectedBrand,
            dbBrands = dbBrands,
            onPick = onPick,
            onDismiss = { sheetExpanded = false }
        )
    }
}

/** Enkeltvalg (Equipment) bruger fyld + fed tekst uden hoppende flueben; flervalg beholder flueben (#144.11). */
@Composable
private fun EditorChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    enabled: Boolean = true,
    multiSelect: Boolean = false
) {
    IronLogFilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        multiSelect = multiSelect,
        showSelectedCheck = false,
        leadingIcon = if (selected && multiSelect) {
            {
                Icon(
                    Lucide.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .size(EditorChipCheckSize)
                        .testTag(editorChipCheckTag(label))
                )
            }
        } else null,
        label = { Text(label) }
    )
}

/** Testhåndtag: fluebenet findes kun på valgte flervalgschips. */
internal fun editorChipCheckTag(label: String): String = "editor-chip-check-$label"

private val EditorChipCheckSize = 18.dp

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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleRow(
    title: String,
    hint: String,
    selected: Set<MuscleGroup>,
    full: Boolean,
    onToggle: (MuscleGroup) -> Unit
) {
    FormSection(title = title) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        MuscleChipFlow(selected = selected, full = full, onToggle = onToggle)
    }
}

@Composable
private fun ExpandableSecondaryMuscles(
    selected: Set<MuscleGroup>,
    full: Boolean,
    onHeaderClick: () -> Unit,
    onToggle: (MuscleGroup) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val summary = remember(selected) {
        if (selected.isEmpty()) {
            "Optional · up to 2"
        } else {
            selected.sortedBy { it.ordinal }.joinToString(", ") { it.displayName() }
        }
    }
    Surface(
        shape = GroupShape,
        color = CardContainer,
        border = CardDefaultBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight)
                    .clickable {
                        onHeaderClick()
                        haptic.perform(TouchRole.TICK)
                        expanded = !expanded
                    }
                    .semantics { role = Role.Button }
                    .padding(horizontal = ScreenPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Secondary muscles",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                RowChevron(expanded = expanded, targetName = "Secondary muscles")
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp)
                ) {
                    Text(
                        text = "Up to 2, optional.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    MuscleChipFlow(selected = selected, full = full, onToggle = onToggle)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleChipFlow(
    selected: Set<MuscleGroup>,
    full: Boolean,
    onToggle: (MuscleGroup) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MuscleGroup.entries.forEach { muscle ->
            val isSelected = muscle in selected
            EditorChip(
                selected = isSelected,
                onClick = { onToggle(muscle) },
                enabled = isSelected || !full,
                multiSelect = true,
                label = muscle.displayName()
            )
        }
    }
}
