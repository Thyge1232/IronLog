package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.TextBlue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.heading
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.TouchRole
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val COMPARISON_CAPTION = "vs same workout"
private const val PARTIAL_SESSION_VOLUME_RATIO = 0.5f
private const val RPE_DEVIATION_DEADBAND = 0.25f

// PSM-18: Luft under hero-kortet med loft for at bevare synlighed.
private val PostSessionGapCap = 8.dp

            // PSM-18: Centreret arrangement med 24dp loft (AC-18b).
private fun centeredWithGapCap(maxGap: Dp): Arrangement.Vertical =
    object : Arrangement.Vertical {
        override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
            val consumedSize = sizes.fold(0) { a, b -> a + b }
            val leftover = (totalSize - consumedSize).coerceAtLeast(0)
            val bottomGap = leftover.coerceAtMost(maxGap.roundToPx())
            var current = leftover - bottomGap
            sizes.forEachIndexed { index, size ->
                outPositions[index] = current
                current += size
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSessionFlashScreen(
    summary: AnalyticsCalculator.SessionSummary,
    isToday: Boolean,
    activePeriodization: ProgramPeriodization?,
    weekSessionsDone: Int = 0,
    weekSessionsTotal: Int = 0,
    lastBackupAt: Long? = null,
    onAdvanceWeek: () -> Unit,
    onExport: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onDone: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showAdvanceConfirm by rememberSaveable { mutableStateOf(false) }

    val effectiveDone = if (isToday) maxOf(weekSessionsDone, 1) else weekSessionsDone
    val isLastSessionInWeek = weekSessionsTotal == 0 || effectiveDone >= weekSessionsTotal
    if (showAdvanceConfirm) {
        val rollsOver = activePeriodization?.isLastWeekInBlock == true
        val nextWeek = activePeriodization?.nextWeekInBlock ?: 1
        val nextBlockName = activePeriodization?.nextBlockType?.displayName
        val currentBlockName = activePeriodization?.blockType?.displayName
        AlertDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                showAdvanceConfirm = false
            },
            title = {
                Text(
                    text = if (rollsOver && nextBlockName != null) "Start $nextBlockName?"
                    else "Advance to Week $nextWeek?",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                Text(
                    if (rollsOver && nextBlockName != null && currentBlockName != null) {
                        "Completes $currentBlockName and begins $nextBlockName (Week 1)."
                    } else {
                        "Advances active program to Week $nextWeek."
                    }
                )
            },
            confirmButton = {
                // P4-note: the only AlertDialog in the app whose confirm is a filled button
                // rather than a TextButton. Deliberate — this one is forward-going, not
                // destructive, and it is the action the lifter came to the screen for.
                IronLogPrimaryButton(
                    text = "Advance",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        showAdvanceConfirm = false
                        onAdvanceWeek()
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showAdvanceConfirm = false
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) { Text("CANCEL") }
            }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
            // P26: Hairline + shadow adskiller foden fra scrollende indhold.
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    BackupAgeLine(
                        lastBackupAt = lastBackupAt,
                        onBackup = onNavigateToBackup,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    // UX-01: FINISH bærer primær vægt; Export er sekundær utility-knap.
                    IronLogPrimaryButton(
                        text = "Done",
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight
                    )
                    // UX-03: Neutral onSurface farve så Export ikke ligner afslutning.
                    TextButton(
                        onClick = onExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SecondaryActionHeight),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(
                            "Export CSV",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        // #1 + #6: Fælles faseklassifikation for PR-note, statuschip og volumenændring.
        val isNonTestingPhase = activePeriodization?.blockType?.let {
            it == BlockType.ACCUMULATION || it == BlockType.INTENSIFICATION
        } == true
        val heroName = if (isNonTestingPhase && summary.topBlockLiftName != null)
            summary.topBlockLiftName else summary.topLiftName
        val heroDelta = if (isNonTestingPhase && summary.topBlockLiftDelta != null)
            summary.topBlockLiftDelta else summary.topLiftDelta
        // PSM-18: same condition the hero-card "if" below tests. False means the card renders
        // nothing and the periodization card is the last thing on screen.
        val heroCardPresent = summary.totalCompletedSets > 0 && heroName != null && heroDelta != null
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(paddingValues)
                .padding(
                    start = SheetPadding,
                    end = SheetPadding,
                    top = 24.dp,
        // PSM-18: 24dp luft ved hero-kort; 16dp i fallback uden hero.
                    bottom = if (heroCardPresent) 24.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            // PSM-18: unchanged (Arrangement.Top) whenever the hero card is present — AC-18b.
            verticalArrangement = if (heroCardPresent) Arrangement.Top
            else centeredWithGapCap(PostSessionGapCap)
        ) {
            // UX-06: the "SESSION REPORT" eyebrow is gone. Two stacked headers said one thing —
            // and the scaffold's top bar already names the session on this same screen, so it was
            // the third label above the fold before any data appeared.
            Text(
                "WORKOUT COMPLETE",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // isNonTestingPhase is hoisted above the Scaffold content Column (PSM-18).
                val prFootnote = if (summary.prsBroken == 0) {
                    if (isNonTestingPhase) "expected this phase" else "none this session"
                } else null

                val volumeDeltaText = summary.volumeDeltaKg?.let { d ->
                    val sign = if (d >= 0.0) "+" else "−"
                    "$sign${String.format(Locale.US, "%,d", kotlin.math.abs(d).roundToInt())}\u00A0KG"
                }
                val volumeDeltaCaption = remember(summary) {
                    if (summary.volumeDeltaKg == null) null else buildString {
                        append(COMPARISON_CAPTION)
                        val prev = summary.previousSessionTonnage
                        val ratio = if (prev != null && prev > 0.0) summary.totalTonnage / prev else 1.0
                        // Viser volumenretning uden overfortolkning; holder 2 linjer.
                        append(when {
                            ratio < PARTIAL_SESSION_VOLUME_RATIO -> " · shorter session"
                            ratio > 1.0f / PARTIAL_SESSION_VOLUME_RATIO -> " · last was shorter"
                            else -> {
                                val pct = ((ratio - 1.0) * 100).roundToInt()
                                if (pct == 0) "" else " · ${if (pct > 0) "+" else "−"}${
                                    kotlin.math.abs(pct)
                                }%"
                            }
                        })
                    }
                }
                val durationDeltaText = summary.durationDeltaMinutes?.takeIf { it != 0L }?.let { d ->
                    "${if (d > 0) "+" else "−"}${kotlin.math.abs(d)}\u00A0MIN"
                }
                // #8-rest: lifts the headline did not surface (rep-gated in calculator).
                val otherLifts = remember(summary) {
                    summary.liftDeltas.filterNot {
                        it.name == summary.topLiftName &&
                                kotlin.math.abs(it.deltaKg - (summary.topLiftDelta ?: 0.0)) < 0.001
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiBlock(
                        label = "Duration",
                        value = summary.durationMinutes.toString(),
                        unit = "MIN",
                        // Neutral chip for varighed: ændring i tid er fakta, ikke succes/fejl.
                        deltaText = durationDeltaText,
                        deltaPositive = false,
                        deltaCaption = durationDeltaText?.let { COMPARISON_CAPTION },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    val volumeFootnote = summary.densityKgPerMin?.let { density ->
                        val dText = "${density.roundToInt()}\u00A0kg/min"
                        summary.densityDeltaPercent?.takeIf { it != 0 }?.let { pct ->
                            "$dText (${if (pct > 0) "+" else "−"}${kotlin.math.abs(pct)}%)"
                        } ?: dText
                    } ?: "all completed sets"

                    KpiBlock(
                        label = "Volume",
                        value = formatTonnage(summary.totalTonnage),
                        unit = "KG",
                        footnote = volumeFootnote,
                        deltaText = volumeDeltaText,
                        deltaPositive = (summary.volumeDeltaKg ?: 0.0) > 0.0,
                        deltaCaption = volumeDeltaCaption,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                    // IntrinsicSize.Max sikrer at vertikal divider kan udfylde højden.
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RpeStatusKpiBlock(
                        hasRpeData = summary.hasRpeData,
                        deviation = summary.avgSignedRpeDeviation,
                        matchPercent = summary.rpeCompliancePercent,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    val showBlockPRs = isNonTestingPhase && summary.blockPRsBroken >= 0
                    KpiBlock(
                        label = if (showBlockPRs) "Block PRs" else "PRs",
                        value = (if (showBlockPRs) summary.blockPRsBroken else summary.prsBroken).toString(),
                        unit = "",
                        highlight = (if (showBlockPRs) summary.blockPRsBroken else summary.prsBroken) > 0,
                        footnote = when {
                        // UX-06: Viser eksplicit caption også ved 0 PRs for visuel balance.
                            showBlockPRs && summary.blockPRsBroken == 0 -> "none in ${activePeriodization?.blockType?.displayName}"
                            showBlockPRs -> "in ${activePeriodization?.blockType?.displayName}"
                            !showBlockPRs && summary.prsBroken == 0 -> prFootnote
                            else -> null
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                // UX-04 / Post-session polish: info banner placed below the complete 2x2 grid.
                if (
                    activePeriodization?.blockType?.expectsLowerVolume == true &&
                    (summary.volumeDeltaKg ?: 0.0) < 0.0
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        // H2-#2: decorative icon (no onClick, no contentDescription) -> 24dp
                        // visual signifier, 8dp of air. Unchanged from the in-tile version.
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Lower volume expected in ${activePeriodization.blockType.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
                Spacer(modifier = Modifier.height(24.dp))
// ── 3. PERFORMANCE ──
                // isNonTestingPhase, heroName, heroDelta and heroCardPresent are all hoisted
                // above the Scaffold content Column (PSM-18 needs heroCardPresent before then).

        // PSM-06: Hero-kortets overskrift matcher PR-typen (all-time vs block).
                if (heroCardPresent) {
                    val hero = heroName      // non-null copies — a smart cast does not survive
                    val delta = heroDelta    // the crossing into IndustrialSectionCard's lambda
                    IndustrialSectionCard {
                        // Primær header: Block PR i non-testing, All-Time i testing
                        // blockName rather than a smart cast on activePeriodization: hoisting
                        // isNonTestingPhase out of this lambda took the smart cast with it.
                        val blockName = activePeriodization?.blockType?.displayName
                        val primaryTitle = if (isNonTestingPhase && blockName != null && summary.topBlockLiftName != null) {
                            "e1RM vs $blockName Best"
                        } else {
                            // PSM-19: no period after "vs" — matches the block-name branch above,
                            // which is the one already photographed and approved across three
                            // rounds without comment.
                            "e1RM vs All-Time Best"
                        }

                        Text(primaryTitle, style = MaterialTheme.typography.labelSmall,
                            color = TextBlue,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                    // All-time linjen følger samme løft som hero-kortet for konsistens.
                        val allTimeForHero = remember(summary, hero) {
                            summary.liftDeltas.firstOrNull { it.name == hero }
                        }
                    // PSM-11: Korrekt delta mod hhv. blok- og all-time-baseline.
                        val blockBestIsAllTimeBest = allTimeForHero != null &&
                                formatSignedKg(delta) == formatSignedKg(allTimeForHero.deltaKg)
                        // PSM-11: "Block best, not all-time." names the basis NOT used, and it
                        // cannot stand over a line saying the two bases are the same one. When
                        // they differ it is unchanged.
                        if (isNonTestingPhase && !blockBestIsAllTimeBest) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                    // Forklarende note når hero er blok-PR men under all-time rekord.
                                text = "Block best, not all-time.",
                                style = MaterialTheme.typography.bodyMedium, // H2-#3: var labelSmall
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Colour and background come from KgDeltaChip, the string from
                        // formatSignedKg (P22) — the sign rule, including "no sign at zero",
                        // now lives beside its RPE sibling instead of in three copies here.
                        val selectionReason = when {
                            delta > 0.0 && isNonTestingPhase -> "New block PR"
                            delta > 0.0 -> "Top gain"
                            else -> "Top lift"
                        }

                        val deltaText = formatSignedKg(delta)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = selectionReason,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0.0 && isNonTestingPhase) signalPalette(SignalRole.SUCCESS).onTint
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(hero, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    // Basis gentages ikke i chippen for at undgå tekstombrydning.
                            }
                    // Genbruger lokal primitiv uden unødig boxing.
                            KgDeltaChip(
                                text = deltaText,
                                role = if (delta > 0.0) SignalRole.SUCCESS else SignalRole.NEUTRAL
                            )
                        }

                        // Sekundær sammenligning (all-time i non-testing, block i testing)
// H1-#1 + H2-#5-fallback: divider + forklarende label gør øvelsesreferencerne
// entydige uden datamodel-ændring; delta får samme chip-form som øvrige kg-deltaer.
                        if (isNonTestingPhase && allTimeForHero != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            if (blockBestIsAllTimeBest) {
                    // PSM-11: Markerer når all-time og blok-rekord falder sammen.
                                Text(
                                    text = "Block best is also the all-time best.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "All-time — same lift",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        // Not "All-time: <lift>": the section label directly above
                                        // already says "same lift", and the hero names it. Three
                                        // mentions of one exercise inside one card.
                                        text = "vs all-time best",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KgDeltaChip(
                                        text = formatSignedKg(allTimeForHero.deltaKg),
                    // Positiv PR-delta vises altid med succes-signal.
                                        role = if (allTimeForHero.deltaKg > 0.0) SignalRole.SUCCESS
                                        else SignalRole.NEUTRAL
                                    )
                                }
                            }
                        }

                        // The KPI tile counts every block PR; showing only the hero left the rest
                        // unaccounted for — "Block PRs 3" against a single named lift.
                        val otherBlockPRs = remember(summary, hero) {
                            summary.blockLiftDeltas.filter { it.deltaKg > 0.0 && it.name != hero }
                        }
                        if (isNonTestingPhase && otherBlockPRs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                    // UX-08: Tydelig PR-tæller og mærkat adskilt fra blok-PRs.
                                text = otherBlockPRs.size.let { n ->
                                    val block = activePeriodization?.blockType?.displayName ?: "block"
                                    if (n == 1) "Another $block PR" else "$n more $block PRs"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            otherBlockPRs.forEach { lift ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                // UX-02: bodyMedium sikrer tilstrækkelig tekststørrelse og kontrast.
                                        text = lift.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KgDeltaChip(
                                        text = formatSignedKg(lift.deltaKg),
                                        role = SignalRole.SUCCESS
                                    )
                                }
                            }
                        }
                    }
                } else if (summary.totalCompletedSets > 0) {
                // UX-11: Eksplicit tekst ved manglende sammenligningsgrundlag.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nothing to compare against yet — this session sets the baseline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
            // PSM-17: Empty state når session lukkes uden gennemførte sæt.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "No sets completed — nothing was recorded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // ── 4. STATUS ZONE (#14): always renders, never a dead slab ──
                Spacer(modifier = Modifier.height(16.dp))
                when {
                    isToday && activePeriodization != null -> IndustrialSectionCard {
            // LX27: Undgår gentagelse af programnavn fra top-baren.
                        Text("Periodization", style = MaterialTheme.typography.labelSmall, color = TextBlue, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isLastSessionInWeek) {
                            // #2 (P3): advance is SECONDARY (outlined), never a parallel filled/tonal
                            // primary competing with DONE. #1: 56dp (post-heavy-set motoric degradation),
                            // guarded by the confirm dialog above, haptic on trigger.
                            IronLogTertiaryButton(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    showAdvanceConfirm = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                // 56dp, not the tier's 48dp default: #1 — post-heavy-set motoric
                                // degradation. Outlined rather than filled so it never competes
                                // with DONE, which is the #2 (P3) decision this button carries.
                                height = PrimaryActionHeight,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    text = if (activePeriodization.isLastWeekInBlock) "Start ${activePeriodization.nextBlockType.displayName}"
                                    else "Advance to Week ${activePeriodization.nextWeekInBlock}",
            // PSM-N3: 18sp bold sikrer overholdelse af WCAG kontrastkrav.
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // #2: helper sentence replaced by icon+text status chip (meaning via icon+text, not reading)
                            ReportStatusChip(icon = Icons.AutoMirrored.Filled.ArrowForward, text = "Advances program")
                        } else {
                            // #1 (A2): not the last session of the week -> NO tappable advance. Read-only
                            // recognition chip (Surface, no onClick -> no ripple/clickable affordance).
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
            // Inkluderer igangværende session i ugetæller før transaktions-commit.
                                        text = "session $effectiveDone of $weekSessionsTotal",

                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
            // PSM-16: Ingen trailing spacer mod uønsket dobbelt bundluft.
                        }
                    }

                    isToday -> IndustrialSectionCard {
                        Text(
                            "Status",
                            style = MaterialTheme.typography.labelSmall,
                            // P15: TextBlue is the kicker colour (H2-#4); primary was drift —
                            // this card and Periodization sat 70 lines apart with two colours.
                            color = TextBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No active program",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "No program to advance.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> IndustrialSectionCard {
                        Text(
                            "Status",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Past session",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Program marker only advances for today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            // PSM-18: Spacer justeret for at forhindre unødig forskydning.
                if (heroCardPresent) {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }



            // RPE indtastes via numpad med halve trin.

            // #10: SSOT for kg-delta-chips: positiv = success, neutral = surfaceVariant.
@Composable
private fun KgDeltaChip(
    text: String,
    role: SignalRole,
    modifier: Modifier = Modifier
) {
    val palette = signalPalette(role)
    Surface(
        color = palette.tint,
        border = palette.border?.let { BorderStroke(1.dp, it) },
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = DataFontFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.onTint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// VOL-01 (K2): round, do not truncate.
private fun formatTonnage(v: Double): String =
    String.format(Locale.US, "%,d", v.roundToInt())

            // #15: PR-status markeres med succesfarve frem for markeringsfarve.
@Composable
private fun KpiBlock(
    label: String,
    value: String,
    unit: String,
    highlight: Boolean = false,
    emphasis: Boolean = false,
    footnote: String? = null,
    deltaText: String? = null,
    deltaPositive: Boolean = false,
    deltaCaption: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) signalPalette(SignalRole.SUCCESS).tint else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(width = if (emphasis) 2.dp else 1.dp, color = CardHairline),
        modifier = modifier
    )
    {
            // PSM-07: Lodret centrering af indhold i den lavere flise.
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        )
        {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium, // H2-#3: min 12sp
                    color = if (highlight) signalPalette(SignalRole.SUCCESS).onTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
            }
            // PSM-07: no weighted spacer here. This one is the whole finding — it put half the
            // tile's slack between the label and the number, so the number's position depended
            // on how much content happened to sit below it.
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (unit.isNotBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (highlight) signalPalette(SignalRole.SUCCESS).onTint else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            // LX24: Fodnote præciserer om beregning gælder alle sæt eller topsæt.
            if (footnote != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = footnote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            // H1-#4: kg-delta i standard containerform (shapes.medium, tnum).
if (deltaText != null) {
    Spacer(modifier = Modifier.height(6.dp))
    // Deliberately NOT signalRoleForDelta: a fall here is usually the block doing its job,
    // and the comment above has forbidden the error colour for it since this tile was built.
    // Negative reads neutral, and the caller explains why in deltaCaption / contextNote.
    KgDeltaChip(
        text = deltaText,
        role = if (deltaPositive) SignalRole.SUCCESS else SignalRole.NEUTRAL
    )
}
            // LX25: bodySmall (12sp Inter) til sekundære annoteringer.
            if (deltaCaption != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = deltaCaption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
// #2: icon+text status chip. Plain Surface (NOT clickable) -> no ripple, no
// button affordance; meaning carried by icon + text, never color alone (S10).
@Composable
private fun ReportStatusChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}


@Composable
private fun RpeStatusKpiBlock(
    hasRpeData: Boolean,
    deviation: Float?,
    matchPercent: Int,
    modifier: Modifier = Modifier
) {
    val statusLabel: String
    val statusIcon: ImageVector
    when {
        !hasRpeData || deviation == null -> { statusLabel = "No RPE"; statusIcon = Icons.Default.Remove }
        kotlin.math.abs(deviation) < RPE_DEVIATION_DEADBAND -> { statusLabel = "On plan"; statusIcon = Icons.Default.GpsFixed }
        deviation > 0f -> { statusLabel = "Over"; statusIcon = Icons.Default.ArrowUpward }
        else -> { statusLabel = "Under"; statusIcon = Icons.Default.ArrowDownward }
    }
    val deviationText = when {
        !hasRpeData || deviation == null -> "—"
        kotlin.math.abs(deviation) < 0.001f -> "±0.0"
        else -> formatSignedRpeDev(deviation)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, CardHairline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // PSM-09: Ensartet casing ("RPE Match") på tværs af KPI-fliser.
            Text("RPE Match", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(8.dp))
            // UX-05: Viser tankestreg og forklarende tekst når ingen RPE er logget.
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                Text(deviationText, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DataFontFamily, fontWeight = FontWeight.Black, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                if (hasRpeData && deviation != null) {
                    // UX-07: Enkel "RPE"-enhed ved siden af værdien for konsistent KPI-layout.
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RPE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            // UX-10: Statuslinje placeret under værdien svarende til delta-chippen.
            if (hasRpeData && deviation != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(statusIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(statusLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // LX28: Præciserer andel af sæt på plan som supplement til gennemsnitlig afvigelse.
            Text(
                // UX-05: "—" here was the third dash. The tile has no number to qualify in this
                // state, so the slot says why rather than repeating that there is nothing.
                // "this session" dropped: the whole screen is one session.
                if (hasRpeData) "$matchPercent% of sets on plan" else "no RPE logged",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

