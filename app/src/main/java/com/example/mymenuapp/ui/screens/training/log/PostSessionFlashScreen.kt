package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.TextBlue
import com.composables.icons.lucide.CalendarArrowUp
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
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
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.TouchRole
import java.util.Locale
import kotlin.math.roundToInt

private const val COMPARISON_CAPTION = "vs same workout"
private const val PARTIAL_SESSION_VOLUME_RATIO = 0.5f
private const val RPE_DEVIATION_DEADBAND = 0.25f

private val PostSessionGapCap = 8.dp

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
        IronLogConfirmDialog(
            title = if (rollsOver && nextBlockName != null) "Start $nextBlockName?"
            else "Advance to Week $nextWeek?",
            body = if (rollsOver && nextBlockName != null && currentBlockName != null) {
                "Completes $currentBlockName and begins $nextBlockName (Week 1)."
            } else {
                "Advances active program to Week $nextWeek."
            },
            confirmLabel = "Advance",
            onConfirm = {
                showAdvanceConfirm = false
                onAdvanceWeek()
            },
            onDismiss = { showAdvanceConfirm = false },
            dismissLabel = "Cancel",
            destructive = false,
            icon = Lucide.CalendarArrowUp
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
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
                    IronLogPrimaryButton(
                        text = "Done",
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight
                    )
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
        val isNonTestingPhase = activePeriodization?.blockType?.let {
            it == BlockType.ACCUMULATION || it == BlockType.INTENSIFICATION
        } == true
        val heroName = if (isNonTestingPhase && summary.topBlockLiftName != null)
            summary.topBlockLiftName else summary.topLiftName
        val heroDelta = if (isNonTestingPhase && summary.topBlockLiftDelta != null)
            summary.topBlockLiftDelta else summary.topLiftDelta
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
                    bottom = if (heroCardPresent) 24.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (heroCardPresent) Arrangement.Top
            else centeredWithGapCap(PostSessionGapCap)
        ) {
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
                            showBlockPRs && summary.blockPRsBroken == 0 -> "none in ${activePeriodization?.blockType?.displayName}"
                            showBlockPRs -> "in ${activePeriodization?.blockType?.displayName}"
                            !showBlockPRs && summary.prsBroken == 0 -> prFootnote
                            else -> null
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                if (
                    activePeriodization?.blockType?.expectsLowerVolume == true &&
                    (summary.volumeDeltaKg ?: 0.0) < 0.0
                ) {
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
                            text = "Lower volume expected in ${activePeriodization.blockType.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
                Spacer(modifier = Modifier.height(24.dp))

                if (heroCardPresent) {
                    val hero = heroName
                    val delta = heroDelta
                    IndustrialSectionCard {
                        val blockName = activePeriodization?.blockType?.displayName
                        val primaryTitle = if (isNonTestingPhase && blockName != null && summary.topBlockLiftName != null) {
                            "e1RM vs $blockName Best"
                        } else {
                            "e1RM vs All-Time Best"
                        }

                        Text(primaryTitle, style = MaterialTheme.typography.labelSmall,
                            color = TextBlue,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                        val allTimeForHero = remember(summary, hero) {
                            summary.liftDeltas.firstOrNull { it.name == hero }
                        }
                        val blockBestIsAllTimeBest = allTimeForHero != null &&
                                formatSignedKg(delta) == formatSignedKg(allTimeForHero.deltaKg)
                        if (isNonTestingPhase && !blockBestIsAllTimeBest) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Block best, not all-time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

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
                            }
                            KgDeltaChip(
                                text = deltaText,
                                role = if (delta > 0.0) SignalRole.SUCCESS else SignalRole.NEUTRAL
                            )
                        }

                        if (isNonTestingPhase && allTimeForHero != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            if (blockBestIsAllTimeBest) {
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
                                        text = "vs all-time best",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KgDeltaChip(
                                        text = formatSignedKg(allTimeForHero.deltaKg),
                                        role = if (allTimeForHero.deltaKg > 0.0) SignalRole.SUCCESS
                                        else SignalRole.NEUTRAL
                                    )
                                }
                            }
                        }

                        val otherBlockPRs = remember(summary, hero) {
                            summary.blockLiftDeltas.filter { it.deltaKg > 0.0 && it.name != hero }
                        }
                        if (isNonTestingPhase && otherBlockPRs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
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
                Spacer(modifier = Modifier.height(16.dp))
                when {
                    isToday && activePeriodization != null -> IndustrialSectionCard {
                        Text("Periodization", style = MaterialTheme.typography.labelSmall, color = TextBlue, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isLastSessionInWeek) {
                            IronLogTertiaryButton(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    showAdvanceConfirm = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                height = PrimaryActionHeight,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    text = if (activePeriodization.isLastWeekInBlock) "Start ${activePeriodization.nextBlockType.displayName}"
                                    else "Advance to Week ${activePeriodization.nextWeekInBlock}",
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
                            ReportStatusChip(icon = Icons.AutoMirrored.Filled.ArrowForward, text = "Advances program")
                        } else {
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
                                        text = "session $effectiveDone of $weekSessionsTotal",

                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    isToday -> IndustrialSectionCard {
                        Text(
                            "Status",
                            style = MaterialTheme.typography.labelSmall,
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
                if (heroCardPresent) {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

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
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.onTint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun formatTonnage(v: Double): String =
    String.format(Locale.US, "%,d", v.roundToInt())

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
                    style = MaterialTheme.typography.labelMedium,
                    color = if (highlight) signalPalette(SignalRole.SUCCESS).onTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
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
            if (footnote != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = footnote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
if (deltaText != null) {
    Spacer(modifier = Modifier.height(6.dp))
    KgDeltaChip(
        text = deltaText,
        role = if (deltaPositive) SignalRole.SUCCESS else SignalRole.NEUTRAL
    )
}
            if (deltaCaption != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = deltaCaption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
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
            Text("RPE Match", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                Text(deviationText, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                if (hasRpeData && deviation != null) {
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
            if (hasRpeData && deviation != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(statusIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(statusLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                if (hasRpeData) "$matchPercent% of sets on plan" else "no RPE logged",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

