package com.example.mymenuapp.ui.screens.training.volume

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.muscleShortCode
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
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
    val surface by vm.editSurface.collectAsStateWithLifecycle()
    val foldOpen by vm.baselinesOpen.collectAsStateWithLifecycle()
    val selectedWeek by vm.selectedWeekIndex.collectAsStateWithLifecycle()
    val expanded by vm.expandedMuscle.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val baselineUndo by vm.baselineUndo.collectAsStateWithLifecycle()

    // ── Popup-redigering for øvelsessæt ──
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }

    LaunchedEffect(baselineUndo) {
        val undo = baselineUndo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "${undo.muscle.displayName()} baseline updated",
            actionLabel = "UNDO",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) vm.undoBaseline()
    }

    BackHandler(enabled = surface == VolumeCockpitViewModel.EditSurface.BASELINES) {
        vm.exitBaselinesEditing()
    }

    Scaffold(
        modifier = modifier,
        topBar = { CompactIndustrialTopBar(title = "VOLUME", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
            contentPadding = PaddingValues(bottom = 32.dp),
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
                }
            }

            // ── ZONE 2: KPI DASHBOARD ──
            item(key = "zone_kpis") {
                KpiDashboard(
                    week = s.week,
                    delta = s.delta,
                    fallbackTotalTargets = s.rows.sumOf { it.chain.target },
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
            }

            // ── ZONE 3: VOLUME LEDGER (Fast Focus-sortering uden unødvendige toggles) ──
            item(key = "zone_ledger") {
                IndustrialSectionCard(
                    title = "Volume Ledger",
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Fast statuslinje (Zero Layout-Jank)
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
                                    text = if (s.inBandCount == 1) "1 muscle on target" else "${s.inBandCount} muscles on target",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "0 muscles on target",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        if (s.rows.isEmpty()) {
                            EmptyStateCompact(
                                title = "No visible muscles",
                                subtitle = "Adjust muscle visibility in Program Builder",
                                icon = Icons.Default.FitnessCenter,
                                actionLabel = "BACK TO BUILDER",
                                onAction = {
                                    editorHost?.openTargetEditor()
                                    onBack()
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            )
                        } else {
                            val zeroRows = s.rows.filter { it.planned == 0 }
                            val activeRows = s.rows.filter { it.planned > 0 }

                            activeRows.forEachIndexed { index, row ->
                                if (index > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                LedgerRowView(
                                    row = row,
                                    expanded = expanded == row.muscle,
                                    onToggle = { vm.toggleExpanded(row.muscle) },
                                    onSupplier = { sup ->
                                        if (editorHost != null) {
                                            editingSupplier = sup
                                        }
                                    }
                                )
                            }

                            if (zeroRows.isNotEmpty()) {
                                var zeroGroupOpen by rememberSaveable { mutableStateOf(false) }
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = MaterialTheme.shapes.small,
                                        border = BorderStroke(1.dp, CardHairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable(onClickLabel = "Show inactive muscles") { zeroGroupOpen = !zeroGroupOpen }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "ZERO VOLUME (${zeroRows.size}) · " +
                                                        zeroRows.joinToString(" ") { muscleShortCode(it.muscle) },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = DataFontFamily,
                                                    fontWeight = FontWeight.Bold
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
                                    }

                                    if (zeroGroupOpen) {
                                        Column(modifier = Modifier.padding(top = 4.dp)) {
                                            zeroRows.forEachIndexed { zIndex, row ->
                                                if (zIndex > 0) {
                                                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                                }
                                                LedgerRowView(
                                                    row = row,
                                                    expanded = expanded == row.muscle,
                                                    onToggle = { vm.toggleExpanded(row.muscle) },
                                                    onSupplier = { sup ->
                                                        if (editorHost != null) {
                                                            editingSupplier = sup
                                                        }
                                                    }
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

            // ── ZONE 4: ROTATION & BASELINES ──
            item(key = "zone_settings") {
                IndustrialSectionCard(
                    title = "Rotation & Baselines",
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    Text(
                        text = "Rest Days / Rotation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    RotationChips(
                        selected = s.restDaysPerRotation,
                        enabled = editorHost != null,
                        onSet = { editorHost?.setRestDaysPerRotation(it) }
                    )
                    if (editorHost == null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Edit rotation in Program Builder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(4.dp))
                    BaselinesFold(
                        open = foldOpen,
                        rows = s.rows,
                        showGlobalNotice = false,
                        onOpen = { vm.enterBaselinesEditing(s.rows.map { it.muscle }) },
                        onClose = { vm.exitBaselinesEditing() },
                        onSetBaseline = { m, v -> vm.setBaseline(m, v) }
                    )
                }
            }
        }
    }

    // ── Model A: Kompakt Popup Sheet til justering af øvelsessæt ──
    val activeSupplier = editingSupplier
    if (activeSupplier != null && editorHost != null) {
        SupplierSetEditorSheet(
            supplier = activeSupplier,
            onUpdateSets = { newSets ->
                editorHost.updateSlotSets(activeSupplier.dayId, activeSupplier.slotId, newSets)
            },
            onDismiss = { editingSupplier = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierSetEditorSheet(
    supplier: Supplier,
    onUpdateSets: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var currentSets by remember(supplier) { mutableIntStateOf(supplier.countedSets) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IronLogSheetHeader(onClose = onDismiss) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = supplier.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = supplier.dayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IndustrialStepperCard(
                label = "Planned Sets",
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

            IronLogPrimaryButton(
                text = "DONE",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun KpiDashboard(
    week: com.example.mymenuapp.domain.volume.CycleWeek,
    delta: VolumeCockpitViewModel.DeltaLine?,
    fallbackTotalTargets: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CardHairline),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Block Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Week ${week.weekInBlock}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "RPE ${week.baseRpe} · ${week.block.stripCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "×${"%.2f".format(Locale.US, week.multiplier)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (week.block == BlockType.PEAK || week.block == BlockType.DELOAD) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CardHairline)
                    ) {
                        Text(
                            text = if (week.block == BlockType.PEAK) "TAPER" else "DELOAD",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SelectionBlueOnTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, CardHairline),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Total Targets",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    val totalNum = (delta?.totalTargets ?: fallbackTotalTargets).toString()
                    Text(
                        text = totalNum,
                        style = IronLogHeroValue,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "SETS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DataFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                if (delta != null) {
                    val sign = if (delta.percent > 0) "+" else ""
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CardHairline)
                    ) {
                        Text(
                            text = "$sign${delta.percent}%\u00A0${formatVsLabel(delta.vsLabel)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "BASELINE ONLY",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = DataFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatVsLabel(raw: String): String {
    return raw
        .replace("vs.", "vs")
        .replace("vs ", "vs ")
        .replace(" u. ", " W")
        .replace(" U. ", " W")
        .replace(" u.", " W")
        .replace(" U.", " W")
}

@Composable
private fun RotationChips(
    selected: Int,
    enabled: Boolean,
    onSet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(-1 to "Auto", 1 to "1", 2 to "2", 3 to "3").forEach { (v, label) ->
            IronLogFilterChip(
                selected = selected == v,
                enabled = enabled,
                onClick = { onSet(v) },
                label = { Text(label) },
                minHeight = SecondaryActionHeight,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
