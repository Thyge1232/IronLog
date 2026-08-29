package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IncrementSelector
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.ironLogChipColors
import com.example.mymenuapp.ui.components.ironLogSecondaryChipColors
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.MenuScrimOverlay
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BrandMenuMaxHeight = 280.dp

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
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }

    var brandExpanded by remember { mutableStateOf(false) }
    var isBrandMenuOpen by remember { mutableStateOf(false) }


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
        // emphasiseDismiss: the safe option keeps its filled tonal button, so the stronger
        // affordance stays on "keep editing" rather than on the destructive choice. The only
        // dialog in the app that does this — preserved rather than flattened. See P4.
        IronLogConfirmDialog(
            title = "Discard Changes?",
            body = "You have unsaved changes. Are you sure you want to leave?",
            confirmLabel = "DISCARD",
            onConfirm = { viewModel.confirmDiscard(); onBack() },
            onDismiss = { viewModel.cancelDiscard() },
            dismissLabel = "KEEP EDITING",
            emphasiseDismiss = true
        )
    }

    if (uiState.showDeleteDialog) {
        IronLogConfirmDialog(
            title = "Delete Exercise?",
            body = "Are you sure you want to delete '${uiState.name}'? This cannot be undone.",
            confirmLabel = "DELETE",
            onConfirm = { viewModel.confirmDelete() },
            onDismiss = { viewModel.dismissDelete() },
            destructive = true
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CompactIndustrialTopBar(
                title = if (exerciseId == -1L) "CREATE EXERCISE" else "EDIT EXERCISE",
                onBack = { if (uiState.isDirty) viewModel.requestDiscard() else onBack() }
            )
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
                        .navigationBarsPadding() // A#8: Safe insets
                        .padding(BottomBarPadding)
                ) {
                    IronLogPrimaryButton(
                        onClick = {
                            val success = viewModel.saveExercise()
                            if (!success) {
                                haptic.perform(TouchRole.REJECT)
                                coroutineScope.launch { listState.animateScrollToItem(0) }
                            }
                        },
                        enabled = !uiState.isSaving,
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
                            // Slot variant because of the spinner branch above; the label
                            // matches the text overload's convention by hand.
                            Text(
                                "SAVE EXERCISE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    if (exerciseId != -1L && uiState.originalIsCustom) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                viewModel.requestDelete()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "DELETE EXERCISE",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        var advancedExpanded by remember { mutableStateOf(false) }

        // Brand-menuen lukkes ved scroll så popuppen ikke hænger frit
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                isBrandMenuOpen = false
            }
        }

        LaunchedEffect(uiState.isLoading) {
            if (!uiState.isLoading) {
                advancedExpanded =
                    uiState.brand.isNotBlank() || uiState.preferredIncrementKg != 2.5f
            }
        }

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
                    verticalArrangement = Arrangement.spacedBy(24.dp) // #ID 8: Konsekvent 24dp vertikal luft mellem sektioner
                ) {
                    // 1. NAME (Obligatorisk)
                    item(key = "name") {
                        val isError = uiState.showValidationErrors && uiState.name.isBlank()
                        IndustrialSectionCard(
                            title = "Name *",
                        ) {
                            IronLogTextField(
                                value = uiState.name,
                                onValueChange = viewModel::updateName,
                                modifier = Modifier.fillMaxWidth(),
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
                    }

                    // 2. TARGET MUSCLES (Primær obligatorisk + op til 2 sekundære valgfrie)
                    item(key = "muscles") {
                        val isError = uiState.showValidationErrors && uiState.primaryMuscle == null
                        IndustrialSectionCard(
                            title = "Target Muscles *",
                            border = if (isError) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else BorderStroke(1.dp, CardHairline),
                            trailing = {
                                val totalSelected = (if (uiState.primaryMuscle != null) 1 else 0) + uiState.secondaryMuscles.size
                                if (totalSelected > 0) {
                                    Text(
                                        text = "$totalSelected selected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Text(
                                text = "Tap to select your primary muscle. Tap up to 2 more for secondary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MuscleGroup.entries.forEach { muscle ->
                                    val label = muscle.name.replace("_", " ").lowercase()
                                        .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                                    val isPrimary = uiState.primaryMuscle == muscle
                                    val isSecondary = uiState.secondaryMuscles.contains(muscle)
                                    val isSelected = isPrimary || isSecondary

                                    IronLogFilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            haptic.perform(TouchRole.TICK)
                                            viewModel.toggleMuscle(muscle)
                                        },
                                        colors = if (isSecondary) ironLogSecondaryChipColors() else ironLogChipColors(),
                                        label = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(label)
                                                if (isPrimary) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "PRIMARY",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = DataFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFeatureSettings = "tnum"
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
                                                            text = "SEC",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = DataFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFeatureSettings = "tnum"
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

                    // 4. EQUIPMENT (Valgfri)
                    item(key = "equipment") {
                        IndustrialSectionCard(
                            title = "Equipment (optional)",
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EquipmentType.entries.forEach { equip ->
                                    val isSelected = uiState.equipment == equip
                                    val label = equip.name.replace("_", " ").lowercase()
                                        .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                                    IronLogFilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            haptic.perform(TouchRole.TICK)
                                            viewModel.setEquipment(equip)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }

                    // 5. ADVANCED DETAILS: BRAND & INCREMENT (#ID 10: Korrekt menu-forankring under feltet uden overlap)
                    if (uiState.equipment != null && uiState.equipment != EquipmentType.BODYWEIGHT) {
                        item(key = "advanced_details") {
                            IndustrialSectionCard(
                                title = "Brand & Increment (optional)",

                                onHeaderClick = { advancedExpanded = !advancedExpanded },
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // B#3: Header summary
                                        val summary = buildString {
                                            if (uiState.brand.isNotBlank()) append(uiState.brand)
                                            if (uiState.brand.isNotBlank() && uiState.preferredIncrementKg != 2.5f) append(
                                                " · "
                                            )
                                            if (uiState.preferredIncrementKg != 2.5f) {
                                                val inc = uiState.preferredIncrementKg
                                                append(if (inc % 1.0f == 0.0f) "${inc.toInt()} kg" else "${inc} kg")
                                            }
                                        }
                                        if (summary.isNotEmpty()) {
                                            Text(
                                                text = summary,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(end = 8.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = if (advancedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (advancedExpanded) "Collapse" else "Expand",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            ) {
                                AnimatedVisibility(visible = advancedExpanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {

                                        BrandSelector(
                                            selectedBrand = uiState.brand,
                                            onPick = {
                                                haptic.perform(TouchRole.TICK)
                                                viewModel.setBrand(it)
                                            },
                                            isMenuOpen = isBrandMenuOpen,              // TILFØJET
                                            onMenuOpenChange = { isBrandMenuOpen = it }, // TILFØJET
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        // ---- INCREMENT ----
                                        Column {
                                            Text(
                                                "Preferred Increment (kg)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            IncrementSelector(
                                                value = uiState.preferredIncrementKg,
                                                onValueChange = viewModel::setPreferredIncrement
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                MenuScrimOverlay(
                    visible = isBrandMenuOpen,
                    onDismiss = { isBrandMenuOpen = false }
                )

            }
        }
    }
}


    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun BrandSelector(
        selectedBrand: String,
        onPick: (String) -> Unit,
        isMenuOpen: Boolean,
        onMenuOpenChange: (Boolean) -> Unit,
        modifier: Modifier = Modifier
    ) {
        var sheetExpanded by remember { mutableStateOf(false) }
        val haptic = LocalHapticFeedback.current

        Box(modifier = modifier) {
            IronLogTextField(
                value = selectedBrand,
                onValueChange = onPick,
                label = { Text("Brand") },
                placeholder = { Text("e.g. Hammer Strength") },
                readOnly = true,
                trailingIcon = {
                    IconButton(onClick = {
                        haptic.perform(TouchRole.TICK)
                        sheetExpanded = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Choose Brand"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
            )
            // Gennemsigtig overlay for at fange klik over hele feltet
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable {
                        haptic.perform(TouchRole.TICK)
                        sheetExpanded = true
                    }
            )
        }

        if (sheetExpanded) {
            ModalBottomSheet(
                onDismissRequest = { sheetExpanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SheetPadding)
                        .padding(bottom = 24.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronLogSheetHeader(onClose = { sheetExpanded = false }) {
                        Text(
                            text = "BRAND",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    IronLogTextField(
                        value = selectedBrand,
                        onValueChange = onPick,
                        placeholder = { Text("Custom brand name...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isNonePicked = selectedBrand.isBlank()
                        Surface(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onPick("")
                                sheetExpanded = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isNonePicked) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isNonePicked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 16.dp, end = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Standard / Custom",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNonePicked) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                if (isNonePicked) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        brandPresets.forEach { brand ->
                            val isPicked = brand.equals(selectedBrand, ignoreCase = true)
                            Surface(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onPick(brand)
                                    sheetExpanded = false
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPicked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(PrimaryActionHeight)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 16.dp, end = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = brand,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPicked) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    // A local copy of MenuScrimOverlay stood here, nested inside this composable, and it
    // SHADOWED the import at the top of the file — so the call above resolved to this one and
    // the shared component had no real user at all. Deleted; the import now does its job.
