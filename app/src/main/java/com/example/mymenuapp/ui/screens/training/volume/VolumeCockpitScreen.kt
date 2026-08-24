package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSettingRow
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
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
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
    val selectedWeek by vm.selectedWeekIndex.collectAsStateWithLifecycle()
    val expanded by vm.expandedMuscle.collectAsStateWithLifecycle()

    // ── Popup-redigering for øvelsessæt ──
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    // FUS-2 (fusionsplan §4): Rest days-arket hostes lokalt — samme mønster som editingSupplier.
    var showRestDaysSheet by remember { mutableStateOf(false) }
    // FUS-3 (fusionsplan §4/B3): target-editoren hostes lokalt. Builderens composable body
    // er væk bag showVolumeCockpit-grenens tidlige return — hosting kan ikke bo der.
    var showTargetEditor by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current

    Scaffold(
        modifier = modifier,
        topBar = { CompactIndustrialTopBar(title = "VOLUME", onBack = onBack) }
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
                    // FUS-5 (fusionsplan §4/B5): CycleStrip er inspektion; her er skriveretten.
                    // Kun når den inspicerede uge ≠ programmets uge — efter tryk flytter
                    // currentIndex sig (programInputs genemitterer) og teksten forsvinder.
                    if (editorHost != null && s.currentIndex != null && selectedWeek != s.currentIndex) {
                        Spacer(Modifier.height(8.dp))
                        val targetWeek = CyclePlan.cycle[selectedWeek]
                        Text(
                            text = "SET WEEK ${targetWeek.weekInBlock} AS CURRENT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SecondaryActionHeight)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(onClickLabel = "Set week ${targetWeek.weekInBlock} as current") {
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
                KpiDashboard(
                    week = s.week,
                    delta = s.delta,
                    hasTargets = s.rows.isNotEmpty(),
                    isFirstWeek = selectedWeek == 0,
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
            }

            // ── ZONE 3: VOLUME LEDGER (Fast Focus-sortering uden unødvendige toggles) ──
            item(key = "zone_ledger") {
                // A2-8 (audit runde 2): Den beboede tilstand har ingen global primær-knap —
                // bevidst afvigelse, logføret her. Handlingerne er rækkenære: udvid en muskelrække →
                // tryk på en leverandør → justér sæt (SupplierSetEditorSheet); baselines og hviledage
                // via Zone 4-rækkerne (FUS-2/FUS-3 — folden og chipsene er væk). Uden editorHost er
                // skærmen ren læsning (den fremtidige INSPECT-flade genbruger netop denne skelnen).
                // Chevron på rækkerne tilføjet samme fund: stien fandtes, men var usynlig.
                IndustrialSectionCard(
                    title = "Volume Ledger",
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // A2-1: 'in band' matcher BAND x–y i den udfoldede række — reglen bliver sluttelig.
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
                                    text = if (s.inBandCount == 1) "1 muscle in band" else "${s.inBandCount} muscles in band",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "0 muscles in band",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        // A2-3: synlighedsreglen var usynlig — "No visible muscles" antydede et filter,
                        // hvis regler ingen steder stod. Rækkerne ER alle synlige muskler (zero-gruppen
                        // dækker planned=0); denne linje dækker de skjulte.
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

                        if (s.rows.isEmpty()) {
                            // A2-5: rows er tom UDELUKKENDE når alle 11 muskler er skjult (computeLedger
                            // giver én række pr. ikke-skjult muskel) — derfor 'All muscles hidden',
                            // ikke 'No muscles assigned yet'.
                            EmptyStateCompact(
                                title = "No muscles visible",
                                subtitle = "Unhide muscles to see your volume ledger",
                                icon = Icons.Default.FitnessCenter,
                                // FUS-4 (fusionsplan §4): handlingen bor i cockpittet — editoren
                                // åbnes ét tap væk, ingen onBack-løbetur gennem builderen.
                                // Uden editorHost er tomtilstanden ren information (no-op).
                                actionLabel = if (editorHost != null) "EDIT MUSCLES" else null,
                                onAction = { showTargetEditor = true },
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
                                            // #VC-14: 44dp var under 48dp-minimum. Samme token som
                                            // skærmens øvrige sekundære handlinger, ikke en ny literal.
                                            .heightIn(min = SecondaryActionHeight)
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

            // ── ZONE 4: REST DAYS & BASELINES (FUS-2/B6: "Rotation" er det døde navn) ──
            item(key = "zone_settings") {
                IndustrialSectionCard(
                    title = "Rest Days & Baselines",
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                ) {
                    // FUS-2 (fusionsplan §4): rotation-chips erstattet af setting-række + sheet.
                    // Rækkens værdi viser det resolvede tal ("Auto · 3"), ikke kun mode-ordet.
                    // Uden editorHost er klik no-op, ikke pop (INSPECT-fladen) — rækken er
                    // read-only, note under den forklarer hvor man redigerer.
                    IronLogSettingRow(
                        icon = Icons.Default.CalendarMonth,
                        label = "Rest days",
                        onClick = if (editorHost != null) {
                            { showRestDaysSheet = true }
                        } else null
                    ) {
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
                    // FUS-3 (fusionsplan §4/B4): BaselinesFold er væk — rækken åbner editoren
                    // oven på cockpittet. Sheetet dækker ALLE muskler (også skjulte og 0-sets),
                    // så foldens begrænsning (kun synlige) forsvinder med den.
                    Column {
                        IronLogSettingRow(
                            icon = Icons.Default.Tune,
                            label = "Baselines",
                            onClick = if (editorHost != null) {
                                { showTargetEditor = true }
                            } else null
                        ) {
                            Text(
                                text = "${s.rows.size} muscles",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = DataFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        // FUS-3 (fusionsplan §5.1): scope + persistens-copy fra builderens gamle
                        // "Weekly targets"-række — tillidsinformationen følger med editoren.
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

    // FUS-2: Rest days-arket. Apply lukker HER (kaldestedet), ikke inde i arket — ellers
    // "anvender" et scrim-tap også (fusionsplan F2). Kun med editorHost (FUS-2: no-op uden).
    val current = state
    if (showRestDaysSheet && editorHost != null && current != null) {
        RestDaysSheet(
            currentValue = current.restDaysPerRotation,
            trainingDaysPerRotation = current.trainingDaysPerRotation,
            onApply = { days ->
                editorHost.setRestDaysPerRotation(days)
                showRestDaysSheet = false
            },
            onDismiss = { showRestDaysSheet = false }
        )
    }

    // FUS-3 (fusionsplan §4/B3): cockpit ejer sin instans af target-editoren — parametrene
    // kommer fra editorHost (ProgramBuilderViewModel's uiState-felter), samme kilde som
    // builderens gamle kald. Uden editorHost er der ingen redigering (INSPECT-flade).
    if (showTargetEditor && editorHost != null) {
        MuscleTargetEditorSheet(
            currentBaselines = editorHost.currentBaselines(),
            hiddenMuscles = editorHost.hiddenMuscles(),
            activeBlock = editorHost.activeBlock(),
            volumeMultiplier = editorHost.volumeMultiplier(),
            onDismiss = { showTargetEditor = false },
            onSaveTargets = { targets -> editorHost.saveMuscleTargets(targets) },
            onToggleVisibility = { muscle -> editorHost.toggleMuscleVisibility(muscle) }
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
    hasTargets: Boolean,
    isFirstWeek: Boolean,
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
                    text = "Week ${week.weekInBlock} of ${week.block.maxWeeks}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 14.sp,
                        maxFontSize = MaterialTheme.typography.titleLarge.fontSize
                    )
                )
                Spacer(Modifier.height(2.dp))
                // A2-4: fuldt bloknavn — dekoder ACC/INT-koderne på CycleStripen. Stripen beholder
                // koderne af breddehensyn (#VC-11); valg af segment opdaterer dette kort, så koden
                // er ét blik fra sin udlægning. Canvas'ens contentDescription siger allerede det
                // fulde navn (TalkBack-dekodning fandtes allerede).
                Text(
                    text = week.block.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "RPE ${week.baseRpe}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                // A2-5: multiplikator uden baselines er multiplikation af ingenting — kortet
                // viser den kun når der findes mål at skalere (rows != tom).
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
                if (hasTargets) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = (delta?.totalTargets ?: 0).toString(),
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
                    if (delta != null && !isFirstWeek) {
                        DeltaPill(delta = delta)
                        Spacer(Modifier.height(2.dp))
                        // A2-2/A2-6: referencen er synlig og i sæt — 126 − 100 = +26 kan
                        // efterregnes med synlige værdier alene.
                        Text(
                            text = "Week 1 (×${"%.2f".format(Locale.US, delta.week1Multiplier)}): ${delta.week1Total} sets",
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
                    // A2-5: erstatter "0 SETS / BASELINE ONLY" — "0 af hvad?" var usvareligt.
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

/**
 * A2-2/A2-6: deltaet er i SÆT mod Week 1 — "+26 sets vs Week 1" kan efterregnes
 * mod hero og reference-linjen (126 − 100 = +26). Procenten er væk (per-muskel-
 * afrundinger gjorde den uforklarlig). NEUTRAL: volumevækst er periodiseringens
 * plan, ikke en dom (afvigelse fra auditens fortegnsfarve, planens §8.6).
 *
 * #VC-12-mekanismen er bevaret: BoxWithConstraints + rememberTextMeasurer måler,
 * og ved for lidt plads falder referencen tilbage til "vs W1" — tallet klippes
 * ALDRIG, og "vs" + ugetal overlever altid.
 */
@Composable
private fun DeltaPill(
    delta: VolumeCockpitViewModel.DeltaLine,
    modifier: Modifier = Modifier
) {
    val signed = if (delta.setDelta >= 0) "+${delta.setDelta}" else "−${-delta.setDelta}"
    val full = "$signed sets vs Week 1"
    val short = "$signed sets vs W1"
    val style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val innerPx = constraints.maxWidth - with(density) { 18.dp.roundToPx() }
        val fullWidth = measurer
            .measure(text = full, style = style, maxLines = 1, softWrap = false)
            .size.width
        val text = if (fullWidth <= innerPx) full else short

        Surface(
            color = signalPalette(SignalRole.NEUTRAL).tint,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, CardHairline)
        ) {
            Text(
                text = text,
                style = style,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
