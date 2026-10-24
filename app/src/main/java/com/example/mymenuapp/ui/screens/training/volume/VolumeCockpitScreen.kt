package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.RepeatablePressBox
import com.example.mymenuapp.ui.components.muscleShortCode
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeCockpitScreen(
    onBack: () -> Unit,
    host: VolumeCockpitHost,
    editorHost: VolumeCockpitEditorHost?,
    modifier: Modifier = Modifier,
    vm: VolumeCockpitViewModel = hiltViewModel()
) {
    LaunchedEffect(host) { vm.bind(host) }

    val state by vm.state.collectAsStateWithLifecycle()
    val selectedWeek by vm.selectedWeekIndex.collectAsStateWithLifecycle()
    val expanded by vm.expandedMuscle.collectAsStateWithLifecycle()

    val canUndo by remember(editorHost) {
        editorHost?.canUndo ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    }.collectAsStateWithLifecycle()

    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showTargetEditor by remember { mutableStateOf(false) }
    var showCalculationInfo by rememberSaveable { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(editorHost) {
        editorHost?.snackbarEvent?.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = when {
                    event.retry != null -> "Retry"
                    event.withUndo -> "Undo"
                    else -> null
                },
                duration = if (event.withUndo || event.retry != null) SnackbarDuration.Long
                else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                haptic.perform(TouchRole.COMMIT)
                if (event.withUndo) editorHost.undo()
            }
        }
    }

    val topSubtitle = state?.let { s ->
        "${s.week.block.stripCode} · Wk ${s.week.weekInBlock} · ×${"%.2f".format(Locale.US, s.week.multiplier)}"
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp + LocalBottomBarPadding.current)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionColor = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.large
                )
            }
        },
        topBar = {
            CompactIndustrialTopBar(
                title = "Volume",
                subtitle = topSubtitle,
                onBack = onBack,
                actions = {
                    if (canUndo) {
                        IconButton(
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                editorHost?.undo()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { pad ->
        val s = state
        if (s == null) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp + LocalBottomBarPadding.current),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── ZONE 1: CYCLE & BLOCK ──
            item(key = "zone_cycle") {
                IndustrialSectionCard(
                    title = "Cycle & Block",
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    CycleStrip(
                        cycle = CyclePlan.cycle,
                        segments = CyclePlan.blockSegments,
                        selectedIndex = selectedWeek,
                        currentIndex = s.currentIndex,
                        onSelect = vm::selectWeek
                    )
                    if (editorHost != null && s.currentIndex != null && selectedWeek != s.currentIndex) {
                        Spacer(Modifier.height(8.dp))
                        val targetWeek = CyclePlan.cycle[selectedWeek]
                        Text(
                            text = "Set ${targetWeek.block.stripCode} · Wk ${targetWeek.weekInBlock} as current",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SecondaryActionHeight)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(onClickLabel = "Set ${targetWeek.block.stripCode} week ${targetWeek.weekInBlock} as current") {
                                    haptic.perform(TouchRole.COMMIT)
                                    editorHost.setProgramWeekIndex(selectedWeek)
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // ── ZONE 2: KPI DASHBOARD ──
            item(key = "zone_kpis") {
                val totalPlanned = s.rows.sumOf { it.planned }
                val totalTargets = s.rows.sumOf { it.chain.target }
                KpiDashboard(
                    week = s.week,
                    delta = s.delta,
                    totalPlanned = totalPlanned,
                    totalTargets = totalTargets,
                    hasTargets = s.hasTargets,
                    isFirstWeek = selectedWeek == 0,
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
            }

            // ── ZONE 3: VOLUME LEDGER ──
            item(key = "zone_ledger") {
                IndustrialSectionCard(
                    title = "Volume Ledger",
                    trailing = {
                        IconButton(
                            onClick = { showCalculationInfo = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "How targets are calculated",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (s.currentIndex != null && selectedWeek != s.currentIndex) {
                            val currentProgWeek = CyclePlan.cycle[s.currentIndex]
                            Text(
                                text = "Inspecting ${s.week.block.stripCode} · Wk ${s.week.weekInBlock} (program is at ${currentProgWeek.block.stripCode} · Wk ${currentProgWeek.weekInBlock})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (s.inBandCount > 0) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = signalPalette(SignalRole.SUCCESS).onTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (s.inBandCount == 1) "1 muscle in band" else "${s.inBandCount} muscles in band",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (s.hasTargets) {
                                val warnPalette = signalPalette(SignalRole.WARNING)
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = warnPalette.onTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "0 muscles in band",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = warnPalette.onTint
                                )
                            } else {
                                Text(
                                    text = "0 muscles in band",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        val totalMuscles = MuscleGroup.entries.size
                        val hiddenCount = totalMuscles - s.rows.size
                        if (s.rows.isNotEmpty() && hiddenCount > 0) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Showing ${s.rows.size} of $totalMuscles muscles · $hiddenCount hidden in Program Builder",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        if (s.hasError) {
                            EmptyStateCompact(
                                title = "Failed to load volume targets",
                                subtitle = "Check storage and retry",
                                icon = Icons.Default.Warning,
                                role = SignalRole.DANGER,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            )
                        } else if (s.rows.isEmpty()) {
                            EmptyStateCompact(
                                title = "No muscles visible",
                                subtitle = "Unhide muscles to see your volume ledger",
                                icon = Icons.Default.FitnessCenter,
                                actionLabel = if (editorHost != null) "Edit muscles" else null,
                                onAction = { showTargetEditor = true },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            )
                        } else {
                            val zeroRows = s.rows.filter { it.planned == 0 }
                            val activeRows = s.rows.filter { it.planned > 0 }

                            activeRows.forEachIndexed { index, row ->
                                if (index > 0) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                LedgerRowView(
                                    row = row,
                                    actual = s.actualByMuscle?.get(row.muscle),
                                    expanded = expanded == row.muscle,
                                    onToggle = {
                                        haptic.perform(TouchRole.TICK)
                                        vm.toggleExpanded(row.muscle)
                                    },
                                    onSupplier = if (editorHost != null) { sup ->
                                        editingSupplier = sup
                                    } else null
                                )
                            }

                            if (zeroRows.isNotEmpty()) {
                                var zeroGroupOpen by rememberSaveable { mutableStateOf(false) }
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                                Column(modifier = Modifier.fillMaxWidth().animateContentSize().padding(top = 8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = SecondaryActionHeight)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable(onClickLabel = "Show inactive muscles") {
                                                haptic.perform(TouchRole.TICK)
                                                zeroGroupOpen = !zeroGroupOpen
                                            }
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Zero volume (${zeroRows.size}) · " +
                                                    zeroRows.joinToString(" ") { muscleShortCode(it.muscle) },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = DataFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = if (zeroGroupOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (zeroGroupOpen) "Collapse zero volume" else "Expand zero volume",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (zeroGroupOpen) {
                                        Column(modifier = Modifier.padding(top = 4.dp)) {
                                            zeroRows.forEachIndexed { zIndex, row ->
                                                if (zIndex > 0) {
                                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                                }
                                                LedgerRowView(
                                                    row = row,
                                                    actual = s.actualByMuscle?.get(row.muscle),
                                                    expanded = expanded == row.muscle,
                                                    onToggle = {
                                                        haptic.perform(TouchRole.TICK)
                                                        vm.toggleExpanded(row.muscle)
                                                    },
                                                    onSupplier = if (editorHost != null) { sup ->
                                                        editingSupplier = sup
                                                    } else null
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

            // ── ZONE 4: REST DAYS & BASELINES ──
            item(key = "zone_settings") {
                IndustrialSectionCard(
                    title = "Rest Days & Baselines",
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    val currentRestDays = s.restDaysPerRotation
                    val trainingDays = s.trainingDaysPerRotation
                    val resolvedAuto = if (trainingDays in 1..7) 7 - trainingDays else 0

                    val canDecrease = if (editorHost == null) false
                    else if (currentRestDays == -1) (resolvedAuto > 0)
                    else true

                    val canIncrease = if (editorHost == null) false
                    else if (currentRestDays == -1) (resolvedAuto < 7)
                    else currentRestDays < 7

                    val onDecreaseRestDays: () -> Unit = {
                        if (editorHost != null) {
                            val next = when {
                                currentRestDays == -1 -> (resolvedAuto - 1).coerceAtLeast(0)
                                currentRestDays == 0 -> -1
                                else -> (currentRestDays - 1).coerceAtLeast(-1)
                            }
                            editorHost.setRestDaysPerRotation(next)
                        }
                    }

                    val onIncreaseRestDays: () -> Unit = {
                        if (editorHost != null) {
                            val next = when {
                                currentRestDays == -1 -> (resolvedAuto + 1).coerceAtMost(7)
                                else -> (currentRestDays + 1).coerceAtMost(7)
                            }
                            editorHost.setRestDaysPerRotation(next)
                        }
                    }

                    IronLogSettingRow(
                        icon = Icons.Default.CalendarMonth,
                        label = "Rest days",
                        onClick = null
                    ) {
                        if (editorHost != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 4.dp)
                            ) {
                                RepeatablePressBox(
                                    onStep = onDecreaseRestDays,
                                    enabled = canDecrease,
                                    pressedShape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Decrease rest days"
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = null,
                                        tint = if (canDecrease) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = restDaysValueLabel(s.restDaysPerRotation, s.trainingDaysPerRotation),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DataFontFamily,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                RepeatablePressBox(
                                    onStep = onIncreaseRestDays,
                                    enabled = canIncrease,
                                    pressedShape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Increase rest days"
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = if (canIncrease) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = restDaysValueLabel(s.restDaysPerRotation, s.trainingDaysPerRotation),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = DataFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (editorHost == null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Edit in Program Builder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(4.dp))
                    Column {
                        IronLogSettingRow(
                            icon = Icons.Default.Tune,
                            label = "Baselines",
                            onClickLabel = if (editorHost != null) "Edit baselines" else null,
                            onClick = if (editorHost != null) {
                                { showTargetEditor = true }
                            } else null
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${s.rows.size} muscles",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DataFontFamily,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (editorHost != null) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "All programs · saved immediately",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp)
                        )
                    }
                }
            }
        }
    }

    val activeSupplier = editingSupplier
    if (activeSupplier != null && editorHost != null) {
        SupplierSetEditorSheet(
            supplier = activeSupplier,
            onUpdateSets = { newSets ->
                editorHost.updateSlotSets(activeSupplier.dayId, activeSupplier.slotId, newSets)
            },
            onDismiss = {
                editorHost.finishSupplierEditSession()
                editingSupplier = null
            }
        )
    }

    if (showTargetEditor && editorHost != null) {
        MuscleTargetEditorSheet(
            currentBaselines = editorHost.currentBaselines(),
            hiddenMuscles = editorHost.hiddenMuscles(),
            activeBlock = state?.week?.block ?: editorHost.activeBlock(),
            volumeMultiplier = state?.week?.multiplier,
            rotationDays = state?.rotationDays ?: RotationCalculator.DEFAULT_LENGTH_DAYS,
            onDismiss = { showTargetEditor = false },
            onSaveTargets = { targets -> editorHost.saveMuscleTargets(targets) },
            onToggleVisibility = { muscle -> editorHost.toggleMuscleVisibility(muscle) }
        )
    }

    if (showCalculationInfo) {
        TargetCalculationInfoDialog(onDismiss = { showCalculationInfo = false })
    }
}

@Composable
private fun TargetCalculationInfoDialog(onDismiss: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = SheetContainer,
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        icon = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.CircleHelp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        title = {
            Text(
                text = "Volume target calculation",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Weekly muscle targets are computed from your baseline values scaled by the active training block and your rotation schedule:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Target = Baseline × Block\u00A0Multiplier × Rotation\u00A0Factor",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val bullets = listOf(
                        "Baseline" to "Configured per muscle under Baselines.",
                        "Block multiplier" to "Progression intensity based on current cycle week.",
                        "Rotation factor" to "Accounts for training vs. rest days in your split.",
                        "Band" to "Acceptable volume tolerance around the target load."
                    )
                    bullets.forEach { (label, desc) ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "• ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append(label)
                                        append(": ")
                                    }
                                    append(desc)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierSetEditorSheet(
    supplier: Supplier,
    onUpdateSets: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var currentSets by remember(supplier) { mutableIntStateOf(supplier.countedSets) }
    val haptic = LocalHapticFeedback.current

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Dumbbell,
                subtitle = supplier.dayName,
                closeContentDescription = "Close set editor"
            ) {
                Text(
                    text = supplier.exerciseName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Done",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onDismiss()
                }
            )
        }
    ) {
        Spacer(Modifier.height(16.dp))
        IndustrialStepperCard(
            label = "Planned sets",
            value = currentSets.toString(),
            onDecrease = {
                if (currentSets > 1) {
                    currentSets--
                    onUpdateSets(currentSets)
                }
            },
            onIncrease = {
                currentSets++
                onUpdateSets(currentSets)
            },
            decreaseEnabled = currentSets > 1
        )
    }
}

@Composable
private fun KpiDashboard(
    week: com.example.mymenuapp.domain.volume.CycleWeek,
    delta: VolumeCockpitViewModel.DeltaLine?,
    totalPlanned: Int,
    totalTargets: Int,
    hasTargets: Boolean,
    isFirstWeek: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Block Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "RPE\u00A0${week.baseRpe}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (hasTargets) {
                    Text(
                        text = "${"%.2f".format(Locale.US, week.multiplier)}× baseline",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (week.block == BlockType.PEAK || week.block == BlockType.DELOAD) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (week.block == BlockType.PEAK) "Taper" else "Deload",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SelectionBlueOnTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Total Targets",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                if (hasTargets) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = "$totalPlanned of $totalTargets sets"
                        }
                    ) {
                        Text(
                            text = "$totalPlanned / $totalTargets",
                            style = IronLogHeroValue,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 14.sp,
                                maxFontSize = IronLogHeroValue.fontSize
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "sets",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = DataFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    val diff = totalPlanned - totalTargets
                    val deltaLabel = when {
                        diff == 0 -> "On target"
                        diff > 0 -> "+$diff\u00A0sets"
                        else -> "−${-diff}\u00A0sets"
                    }
                    val role = if (diff in -1..1) SignalRole.SUCCESS else SignalRole.NEUTRAL
                    Surface(
                        // NEUTRAL-tint = surfaceVariant = kortets fyld i light (1,00:1).
                        color = if (role == SignalRole.NEUTRAL) MaterialTheme.colorScheme.surfaceContainerHigh else signalPalette(role).tint,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = signalPalette(role).onTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (!isFirstWeek && delta != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Baseline W1: ${delta.week1Total}\u00A0sets",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "No volume targets until muscles are added",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}