package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.domain.volume.VolumeTolerance
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogScreenHeader
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.RepeatablePressBox
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.screens.training.program.create.RetryAction
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeCockpitScreen(
    onBack: () -> Unit,
    host: VolumeCockpitHost,
    editorHost: VolumeCockpitEditorHost?,
    modifier: Modifier = Modifier,
    vm: VolumeCockpitViewModel = hiltViewModel(),
    snackbarHostState: SnackbarHostState? = null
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
            SnackbarHost(
                hostState = hostState,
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
                    if (editorHost != null) {
                        TextButton(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                showTargetEditor = true
                            },
                            modifier = Modifier.heightIn(min = SecondaryActionHeight)
                        ) {
                            Text(
                                text = "Edit baselines",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight(650)
                            )
                        }
                    }
                }
            )
        }
    ) { pad ->
        val s = state
        if (s == null) {
            VolumeCockpitSkeleton(pad)
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp + LocalBottomBarPadding.current),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "zone_cycle") {
                CycleBlockCard(
                    s = s,
                    selectedWeek = selectedWeek,
                    editorHost = editorHost,
                    onSelectWeek = vm::selectWeek
                )
            }

            item(key = "zone_ledger") {
                VolumeLedger(
                    s = s,
                    selectedWeek = selectedWeek,
                    expanded = expanded,
                    onToggle = {
                        haptic.perform(TouchRole.TICK)
                        vm.toggleExpanded(it)
                    },
                    onSupplier = if (editorHost != null && state?.week != null) { sup ->
                        editingSupplier = sup
                    } else null,
                    onInfo = { showCalculationInfo = true },
                    onEditMuscles = { showTargetEditor = true },
                    onRetry = { vm.retryLoad(); vm.retryBaselines() }
                )
            }

            item(key = "zone_settings") {
                RestDaysCard(s = s, editorHost = editorHost, onEditBaselines = { showTargetEditor = true })
            }
        }
    }

    val activeSupplier = editingSupplier
    val currentWeek = state?.week
    if (activeSupplier != null && editorHost != null && currentWeek != null) {
        SupplierSetEditorSheet(
            supplier = activeSupplier,
            onUpdateSets = { newSets ->
                editorHost.updateSlotSets(
                    activeSupplier.dayId,
                    activeSupplier.slotId,
                    newSets,
                    currentWeek.block,
                    currentWeek.weekInBlock
                )
            },
            onDismiss = {
                editorHost.finishSupplierEditSession()
                editingSupplier = null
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
            onToggleVisibility = { muscle -> editorHost.toggleMuscleVisibility(muscle) }
        )
    }

    if (showCalculationInfo) {
        TargetCalculationInfoDialog(onDismiss = { showCalculationInfo = false })
    }
}

@Composable
private fun VolumeCockpitSkeleton(pad: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad)
            .padding(horizontal = ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Loading volume…",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        SkeletonBlock(height = 180.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBlock(height = 112.dp, modifier = Modifier.weight(1f))
            SkeletonBlock(height = 112.dp, modifier = Modifier.weight(1f))
        }
        repeat(2) { SkeletonBlock(height = 64.dp) }
    }
}

/** B7-15: fladerne står stille, så loading ikke ligner indhold, der er ved at loade færdigt. */
@Composable
private fun SkeletonBlock(height: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) { }
}

@Composable
private fun CycleBlockCard(
    s: VolumeCockpitViewModel.CockpitState,
    selectedWeek: Int,
    editorHost: VolumeCockpitEditorHost?,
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
        Spacer(Modifier.height(4.dp))
        Text(
            text = PLANNED_SETS_NOTE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val note = weekCountNote(
            block = s.week.block,
            hasTargets = s.hasTargets,
            countedTargets = s.rows.countedTargets(),
            hasError = s.hasError
        )
        if (note != null) {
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
                maxLines = 1,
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
    return "Only Block sync exercises change: $scope. HIT, Straight sets, Manual, Custom and " +
        "Double progression keep their own scheme."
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
private fun VolumeLedger(
    s: VolumeCockpitViewModel.CockpitState,
    selectedWeek: Int,
    expanded: MuscleGroup?,
    onToggle: (MuscleGroup) -> Unit,
    onSupplier: ((Supplier) -> Unit)?,
    onInfo: () -> Unit,
    onEditMuscles: () -> Unit,
    onRetry: () -> Unit = {}
) {
    var zeroGroupOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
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
                    text = "Inspecting ${s.week.block.stripCode} · Wk ${s.week.weekInBlock} " +
                        "(program is at ${currentProgWeek.block.stripCode} · Wk ${currentProgWeek.weekInBlock})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Fejlen ejer fladen; båndstatus oveni ville være en dom uden mål (#35).
            if (!s.hasError) InBandLine(s = s)

            val totalMuscles = MuscleGroup.entries.size
            val hiddenCount = totalMuscles - s.rows.size
            if (s.rows.isNotEmpty() && hiddenCount > 0) {
                Text(
                    text = "Showing ${s.rows.size} of $totalMuscles muscles · $hiddenCount hidden in Program Builder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (s.hasError) {
            EmptyStateCompact(
                title = "Failed to load volume targets",
                subtitle = "Check storage and retry",
                icon = Icons.Default.Warning,
                actionLabel = "Retry",
                onAction = onRetry,
                role = SignalRole.DANGER,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            )
        } else if (s.rows.isEmpty()) {
            EmptyStateCompact(
                title = "No muscles visible",
                subtitle = "Unhide muscles to see your volume ledger",
                icon = Icons.Default.FitnessCenter,
                actionLabel = if (onSupplier != null) "Edit baselines" else null,
                onAction = onEditMuscles,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            )
        } else {
            val zeroRows = s.rows.filter { it.planned == 0 }
            val activeRows = s.rows.filter { it.planned > 0 }

            Column(
                modifier = Modifier.padding(horizontal = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                activeRows.forEachIndexed { index, row ->
                    LedgerRowView(
                        row = row,
                        actual = s.actualByMuscle?.let { it[row.muscle] ?: 0 },
                        expanded = expanded == row.muscle,
                        onToggle = { onToggle(row.muscle) },
                        onSupplier = onSupplier,
                        shape = ledgerTileShape(
                            isFirst = index == 0,
                            isLast = index == activeRows.lastIndex && zeroRows.isEmpty()
                        )
                    )
                }

                if (zeroRows.isNotEmpty()) {
                    LedgerTile(
                        shape = ledgerTileShape(
                            isFirst = activeRows.isEmpty(),
                            isLast = !zeroGroupOpen
                        )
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

                    if (zeroGroupOpen) {
                        zeroRows.forEachIndexed { index, row ->
                            LedgerRowView(
                                row = row,
                                actual = s.actualByMuscle?.let { it[row.muscle] ?: 0 },
                                expanded = expanded == row.muscle,
                                onToggle = { onToggle(row.muscle) },
                                onSupplier = onSupplier,
                                shape = ledgerTileShape(
                                    isFirst = false,
                                    isLast = index == zeroRows.lastIndex
                                )
                            )
                        }
                    }
                }
            }
        }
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
    onEditBaselines: () -> Unit
) {
    IndustrialSectionCard(
        title = "Rest days & baselines",
        titleStyle = MaterialTheme.typography.titleSmall,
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
                            MaterialTheme.colorScheme.surfaceContainerHigh,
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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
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
                onClick = if (editorHost != null) onEditBaselines else null
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${s.rows.size} of ${MuscleGroup.entries.size} muscles",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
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
                text = "All programs · saved on Save all",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp)
            )
        }
    }
}

// "In band" er tolerancebåndet fra VolumeTolerance, ikke et skøn (UX-11).
internal fun inBandSummary(count: Int): String {
    val muscles = if (count == 1) "1 muscle" else "$count muscles"
    val tolerance = formatPercent((VolumeTolerance.FACTOR * 100).roundToInt())
    return "$muscles in band (±$tolerance, rounded outward)"
}

internal fun zeroVolumeSummary(count: Int): String =
    if (count == 1) "1 muscle with no volume" else "$count muscles with no volume"
