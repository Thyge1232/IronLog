package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.domain.volume.VolumeTolerance
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperButton
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogScreenHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.VolumeCockpitSkeleton
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.screens.training.program.create.RetryAction
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlin.math.abs
import kotlin.math.roundToInt

private data class EditingSupplierKey(
    val muscle: MuscleGroup,
    val slotUiKey: Long,
    val initialMusclePlanned: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeCockpitScreen(
    onBack: () -> Unit,
    host: VolumeCockpitHost,
    editorHost: VolumeCockpitEditorHost?,
    modifier: Modifier = Modifier,
    vm: VolumeCockpitViewModel = hiltViewModel(),
    snackbarHostState: SnackbarHostState? = null,
    onOpenProgramBuilder: (() -> Unit)? = if (editorHost != null) onBack else null
) {
    DisposableEffect(host, vm) {
        vm.bind(host)
        onDispose { vm.unbind() }
    }

    val state by vm.state.collectAsStateWithLifecycle()
    val selectedWeek by vm.selectedWeekIndex.collectAsStateWithLifecycle()
    val expanded by vm.expandedMuscle.collectAsStateWithLifecycle()

    val canUndo by remember(editorHost) {
        editorHost?.canUndo ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    }.collectAsStateWithLifecycle()

    var editingSupplierKey by remember { mutableStateOf<EditingSupplierKey?>(null) }
    var showTargetEditor by remember { mutableStateOf(false) }
    var showCalculationInfo by rememberSaveable { mutableStateOf(false) }
    var zeroGroupOpen by rememberSaveable { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val hostState = remember(snackbarHostState) { snackbarHostState ?: SnackbarHostState() }

    LaunchedEffect(editorHost) {
        editorHost?.snackbarEvent?.collect { event ->
            val result = hostState.showSnackbar(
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
                when {
                    event.retry == RetryAction.SAVE -> editorHost?.onSave()
                    event.withUndo -> editorHost?.undo()
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = {
            IronLogSnackbarHost(
                hostState = hostState,
                modifier = Modifier.padding(bottom = 80.dp + LocalBottomBarPadding.current)
            )
        },
        topBar = {
            IronLogScreenHeader(
                title = "Volume cockpit",
                titleStyle = MaterialTheme.typography.headlineMedium,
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
            VolumeCockpitSkeleton(modifier = Modifier.fillMaxSize().padding(pad))
            return@Scaffold
        }

        val (activeRows, zeroRows) = remember(s.rows) {
            s.rows.partition { it.planned > 0 }
        }
        val isDeloadRecovery = remember(s.hasError, s.rows, s.week.block, activeRows) {
            !s.hasError && s.rows.isNotEmpty() && s.week.block == BlockType.DELOAD && activeRows.isEmpty()
        }
        val onToggleMuscle: (MuscleGroup) -> Unit = remember(vm, haptic) {
            { muscle ->
                haptic.perform(TouchRole.TICK)
                vm.toggleExpanded(muscle)
            }
        }

        LazyColumn(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp + LocalBottomBarPadding.current)
        ) {
            item(key = "zone_cycle", contentType = "zone_cycle") {
                CycleBlockCard(
                    s = s,
                    selectedWeek = selectedWeek,
                    editorHost = editorHost,
                    isDeloadRecovery = isDeloadRecovery,
                    onSelectWeek = vm::selectWeek
                )
            }

            item(key = "zone_ledger_header", contentType = "ledger_header") {
                VolumeLedgerHeader(
                    s = s,
                    selectedWeek = selectedWeek,
                    isDeloadRecovery = isDeloadRecovery,
                    onInfo = { showCalculationInfo = true },
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            if (s.hasError) {
                item(key = "ledger_error", contentType = "empty_state") {
                    EmptyStateCompact(
                        title = "Failed to load volume targets",
                        subtitle = "Check storage and retry",
                        icon = Icons.Default.Warning,
                        actionLabel = "Retry",
                        onAction = vm::retryLoad,
                        role = SignalRole.DANGER,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }
            } else if (s.rows.isEmpty()) {
                item(key = "ledger_empty", contentType = "empty_state") {
                    EmptyStateCompact(
                        title = "No muscles visible",
                        subtitle = "Unhide muscles to see your volume ledger",
                        icon = Icons.Default.FitnessCenter,
                        actionLabel = if (editorHost != null) "Show muscles" else null,
                        onAction = if (editorHost != null) {
                            { showTargetEditor = true }
                        } else null,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }
            } else if (isDeloadRecovery) {
                item(key = "ledger_deload", contentType = "deload_banner") {
                    DeloadRecoveryBanner()
                }
            } else {
                itemsIndexed(
                    items = activeRows,
                    key = { _, row -> row.muscle.name },
                    contentType = { _, _ -> "ledger_row" }
                ) { index, row ->
                    LedgerRowView(
                        row = row,
                        actual = s.actualByMuscle?.let { it[row.muscle] ?: 0 },
                        expanded = expanded == row.muscle,
                        onToggle = { onToggleMuscle(row.muscle) },
                        onSupplier = if (editorHost != null) { sup ->
                            editingSupplierKey = EditingSupplierKey(row.muscle, sup.slotUiKey, row.planned)
                        } else null,
                        shape = ledgerTileShape(
                            isFirst = index == 0,
                            isLast = index == activeRows.lastIndex && zeroRows.isEmpty()
                        ),
                        modifier = Modifier
                            .padding(horizontal = ScreenPadding)
                            .padding(top = if (index == 0) 0.dp else 4.dp)
                    )
                }

                if (zeroRows.isNotEmpty()) {
                    item(key = "ledger_zero_header", contentType = "ledger_zero_header") {
                        LedgerTile(
                            shape = ledgerTileShape(
                                isFirst = activeRows.isEmpty(),
                                isLast = !zeroGroupOpen
                            ),
                            modifier = Modifier
                                .padding(horizontal = ScreenPadding)
                                .padding(top = if (activeRows.isEmpty()) 0.dp else 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                                    .heightIn(min = SecondaryActionHeight)
                                    .clickable(onClickLabel = "Show inactive muscles") {
                                        zeroGroupOpen = !zeroGroupOpen
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = zeroVolumeSummary(zeroRows.size),
                                    style = MaterialTheme.typography.labelSmall,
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
                        }
                    }

                    if (zeroGroupOpen) {
                        itemsIndexed(
                            items = zeroRows,
                            key = { _, row -> row.muscle.name },
                            contentType = { _, _ -> "ledger_row" }
                        ) { index, row ->
                            LedgerRowView(
                                row = row,
                                actual = s.actualByMuscle?.let { it[row.muscle] ?: 0 },
                                expanded = expanded == row.muscle,
                                onToggle = { onToggleMuscle(row.muscle) },
                                onSupplier = if (editorHost != null) { sup ->
                                    editingSupplierKey = EditingSupplierKey(row.muscle, sup.slotUiKey, row.planned)
                                } else null,
                                shape = ledgerTileShape(
                                    isFirst = false,
                                    isLast = index == zeroRows.lastIndex
                                ),
                                modifier = Modifier
                                    .padding(horizontal = ScreenPadding)
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            item(key = "zone_settings", contentType = "zone_settings") {
                RestDaysCard(
                    s = s,
                    editorHost = editorHost,
                    onEditBaselines = { showTargetEditor = true },
                    onOpenProgramBuilder = onOpenProgramBuilder,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }

    val editingKey = editingSupplierKey
    val currentState = state
    val liveMuscleRow = remember(currentState, editingKey) {
        if (currentState == null || editingKey == null) null
        else currentState.rows.firstOrNull { it.muscle == editingKey.muscle }
    }
    val liveSupplier = remember(liveMuscleRow, editingKey) {
        if (liveMuscleRow == null || editingKey == null) null
        else liveMuscleRow.suppliers.firstOrNull { it.slotUiKey == editingKey.slotUiKey }
    }
    LaunchedEffect(currentState, editingKey, liveSupplier) {
        if (currentState != null && editingKey != null && liveSupplier == null) {
            editorHost?.finishSupplierEditSession()
            editingSupplierKey = null
        }
    }
    val currentWeek = currentState?.week
    if (liveSupplier != null && editorHost != null && currentWeek != null) {
        SupplierSetEditorSheet(
            supplier = liveSupplier,
            muscleRow = liveMuscleRow,
            initialMusclePlanned = editingKey?.initialMusclePlanned ?: liveMuscleRow?.planned ?: 0,
            onUpdateSets = { newSets ->
                editorHost.updateSlotSets(
                    liveSupplier.dayId,
                    liveSupplier.slotId,
                    newSets,
                    currentWeek.block,
                    currentWeek.weekInBlock
                )
            },
            onDismiss = {
                editorHost.finishSupplierEditSession()
                editingSupplierKey = null
            }
        )
    }

    if (showTargetEditor && editorHost != null) {
        val currentBaselines = remember(state) { editorHost.currentBaselines() }
        val hiddenMuscles = remember(state) { editorHost.hiddenMuscles() }
        MuscleTargetEditorSheet(
            currentBaselines = currentBaselines,
            hiddenMuscles = hiddenMuscles,
            activeBlock = state?.week?.block ?: editorHost.activeBlock(),
            volumeMultiplier = state?.week?.multiplier,
            rotationDays = state?.rotationDays ?: RotationCalculator.DEFAULT_LENGTH_DAYS,
            onDismiss = { showTargetEditor = false },
            onSaveTargets = { targets -> editorHost.saveMuscleTargets(targets) },
            onSaveHiddenMuscles = { hidden -> editorHost.setHiddenMuscleGroups(hidden) }
        )
    }

    if (showCalculationInfo) {
        val example = remember(currentState) {
            if (currentState == null || currentState.hasError) null
            else targetCalculationExample(
                rows = currentState.rows,
                blockMultiplier = currentState.week.multiplier,
                rotationDays = currentState.rotationDays
            )
        }
        TargetCalculationInfoDialog(
            onDismiss = { showCalculationInfo = false },
            example = example
        )
    }
}

@Composable
private fun CycleBlockCard(
    s: VolumeCockpitViewModel.CockpitState,
    selectedWeek: Int,
    editorHost: VolumeCockpitEditorHost?,
    isDeloadRecovery: Boolean,
    onSelectWeek: (Int) -> Unit
) {
    IndustrialSectionCard(
        title = "Cycle & block",
        titleStyle = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(horizontal = ScreenPadding)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            StatColumn(
                label = "Rotation",
                value = "${s.rotationDays} days",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                label = "Training days",
                value = "${s.trainingDaysPerRotation}",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        CycleStrip(
            cycle = CyclePlan.cycle,
            selectedIndex = selectedWeek,
            currentIndex = s.currentIndex,
            onSelect = onSelectWeek
        )
        CycleWeekLine(
            selectedIndex = selectedWeek,
            currentIndex = s.currentIndex,
            editorHost = editorHost,
            blockSyncSummary = remember(s) { editorHost?.blockSyncSummary() }
        )
        val note = weekCountNote(
            block = s.week.block,
            hasTargets = s.hasTargets,
            countedTargets = s.rows.countedTargets(),
            hasError = s.hasError
        )
        if (note != null && !isDeloadRecovery) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal const val SetAsCurrentTag = "cockpit-set-as-current"

/** #116: den valgte uges tal på én linje; programmet skrives kun via "Set as current". */
@Composable
internal fun CycleWeekLine(
    selectedIndex: Int,
    currentIndex: Int?,
    editorHost: VolumeCockpitEditorHost?,
    modifier: Modifier = Modifier,
    blockSyncSummary: BlockSyncSummary? = remember(editorHost, selectedIndex, currentIndex) { editorHost?.blockSyncSummary() }
) {
    val haptic = LocalHapticFeedback.current
    val week = CyclePlan.cycle.getOrNull(selectedIndex) ?: return
    val followsBlock = blockSyncSummary
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = SecondaryActionHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cycleWeekLineText(week.block.weekConfig(week.weekInBlock)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (editorHost != null && currentIndex != null && selectedIndex != currentIndex) {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        editorHost.setProgramWeekIndex(selectedIndex)
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight).testTag(SetAsCurrentTag)
                ) {
                    Text(
                        text = "Set as current",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight(650)
                    )
                }
            }
        }
        if (followsBlock != null) {
            Text(
                text = followsBlockText(followsBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** UX-021: én linje med volumenændringen som procent, RPE og back-offs. */
internal fun cycleWeekLineText(config: WeekConfig): String {
    val base = "Volume ${volumeShiftLabel(config.volumeMultiplier)} · RPE ${formatRpe(config.baseRpe)}"
    val backoff = if (config.backoffSets > 0) {
        "${config.backoffSets} back-offs at ${formatPercent(config.backoffPercent * 100)}"
    } else {
        null
    }
    return if (backoff == null) base else "$base · $backoff"
}

/** Volumenfaktoren er intern aritmetik; brugeren ser ændringen mod 1,0. */
internal fun volumeShiftLabel(multiplier: Float): String {
    val percent = ((multiplier - 1f) * 100f).roundToInt()
    return when {
        percent > 0 -> "+$percent%"
        percent < 0 -> "−${abs(percent)}%"
        else -> "0%"
    }
}

internal fun followsBlockText(summary: BlockSyncSummary): String {
    val names = summary.syncedExerciseNames.filter { it.isNotBlank() }
    val scope = when {
        summary.syncedCount <= 0 -> "0 of ${summary.totalCount} exercises on ${summary.dayName}"
        names.isEmpty() -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName}"
        else -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName} " +
            "(${names.joinToString(", ")})"
    }
    return "Only Block sync exercises change: $scope. Other exercises keep their own plan."
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun VolumeLedgerHeader(
    s: VolumeCockpitViewModel.CockpitState,
    selectedWeek: Int,
    isDeloadRecovery: Boolean,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ScreenPadding, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Volume ledger",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onInfo, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "How targets are calculated",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = ScreenPadding)) {
            if (s.currentIndex != null && selectedWeek != s.currentIndex) {
                val currentProgWeek = CyclePlan.cycle[s.currentIndex]
                Text(
                    text = "Viewing ${s.week.block.stripCode} · Wk ${s.week.weekInBlock} · " +
                        "program at ${currentProgWeek.block.stripCode} · Wk ${currentProgWeek.weekInBlock}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Fejlen ejer fladen; båndstatus oveni ville være en dom uden mål (#35).
            // UX-041: en tom liste har ingen båndstatus at vise; i deload erstattes den af banneret.
            if (!s.hasError && s.rows.isNotEmpty() && !isDeloadRecovery) InBandLine(s = s)

            val totalMuscles = MuscleGroup.entries.size
            val hiddenCount = totalMuscles - s.rows.size
            if (s.rows.isNotEmpty() && hiddenCount > 0) {
                Text(
                    text = "$hiddenCount ${if (hiddenCount == 1) "muscle" else "muscles"} hidden",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InBandLine(s: VolumeCockpitViewModel.CockpitState) {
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
                text = inBandSummary(s.inBandCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = inBandSummary(0),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RestDaysCard(
    s: VolumeCockpitViewModel.CockpitState,
    editorHost: VolumeCockpitEditorHost?,
    onEditBaselines: () -> Unit,
    onOpenProgramBuilder: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    IndustrialSectionCard(
        title = "Rest days & baselines",
        titleStyle = MaterialTheme.typography.titleSmall,
        modifier = modifier.padding(horizontal = ScreenPadding)
    ) {
        val currentRestDays = s.restDaysPerRotation
        val trainingDays = s.trainingDaysPerRotation
        val resolvedAuto = if (trainingDays in 1..7) 7 - trainingDays else 0

        // LOGIC-015: dagslistens hviledage vinder i RotationCalculator, så stepperen må ikke
        // kunne love en rotation den ikke får. Uden editorHost er rækken ren læsning.
        val fromDayList = s.restDaysInList > 0
        val editable = editorHost != null && !fromDayList

        val canDecrease = if (!editable) false
        else if (currentRestDays == -1) (resolvedAuto > 0)
        else true

        val canIncrease = if (!editable) false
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
            if (editable) {
                // DS-011: samme stepperknap som resten af appen — egen sammensætning må ikke opstå.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndustrialStepperButton(
                        icon = Lucide.Minus,
                        onClick = onDecreaseRestDays,
                        enabled = canDecrease,
                        repeatable = true,
                        label = "Decrease rest days",
                        shape = PillShape
                    )
                    Text(
                        text = restDaysValueLabel(currentRestDays, trainingDays),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .widthIn(min = 56.dp)
                            .padding(horizontal = 4.dp)
                    )
                    IndustrialStepperButton(
                        icon = Lucide.Plus,
                        onClick = onIncreaseRestDays,
                        enabled = canIncrease,
                        repeatable = true,
                        label = "Increase rest days",
                        shape = PillShape
                    )
                }
            } else {
                Text(
                    text = if (fromDayList) restDaysFromDayListLabel(s.restDaysInList)
                    else restDaysValueLabel(s.restDaysPerRotation, s.trainingDaysPerRotation),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (!editable) {
            Spacer(Modifier.height(4.dp))
            val builderAction = onOpenProgramBuilder
            val haptic = LocalHapticFeedback.current
            val linkColor = if (builderAction != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (builderAction != null) {
                            Modifier
                                .heightIn(min = SecondaryActionHeight)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Edit in Program Builder"
                                ) {
                                    haptic.perform(TouchRole.TICK)
                                    builderAction()
                                }
                                .padding(horizontal = 4.dp)
                        } else {
                            Modifier.padding(top = 4.dp)
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Edit in Program Builder",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (builderAction != null) FontWeight(650) else FontWeight.Normal
                    ),
                    color = linkColor
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = linkColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(4.dp))
        Column {
            IronLogSettingRow(
                icon = Icons.Default.Tune,
                label = "Baselines",
                onClickLabel = if (editorHost != null) "Edit baselines" else null,
                onClick = if (editorHost != null) onEditBaselines else null
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!s.hasError) {
                        Text(
                            text = "${s.rows.size} visible",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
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
                text = "All programs · saved on Save all",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp)
            )
        }
    }
}

/** LOGIC-015: har dagslisten egne hviledage, viser rækken listens tal — ikke stepperens. */
internal fun restDaysFromDayListLabel(restDaysInList: Int): String =
    "$restDaysInList · from day list"

// "In band" er tolerancebåndet fra VolumeTolerance, ikke et skøn (UX-11).
internal fun inBandSummary(count: Int): String {
    val muscles = if (count == 1) "1 muscle" else "$count muscles"
    val tolerance = formatPercent((VolumeTolerance.FACTOR * 100).roundToInt())
    return "$muscles in band (±$tolerance, rounded outward)"
}

internal fun zeroVolumeSummary(count: Int): String =
    if (count == 1) "1 muscle with no volume" else "$count muscles with no volume"
