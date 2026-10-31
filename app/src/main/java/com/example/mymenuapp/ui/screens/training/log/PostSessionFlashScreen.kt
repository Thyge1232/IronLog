package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.TextBlue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.Equal
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.TriangleAlert
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.SetStatus
import com.example.mymenuapp.ui.components.SetStatusShape
import com.example.mymenuapp.ui.components.formatCount
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.formatWeightInput
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.program.create.AdvancePeriodizationDialog
import com.example.mymenuapp.ui.screens.training.program.create.advanceLabel
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.ControlBorderStroke
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val COMPARISON_CAPTION = "vs same workout"
private const val PARTIAL_SESSION_VOLUME_RATIO = 0.5f
private const val SHORT_SESSIONS_NOTE =
    "Short two sessions in a row, so the weight drops one step"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSessionFlashScreen(
    summary: AnalyticsCalculator.SessionSummary,
    isToday: Boolean,
    activePeriodization: ProgramPeriodization?,
    weekSessionsDone: Int = 0,
    weekSessionsTotal: Int = 0,
    lastBackupAt: Long? = null,
    nextSessionTargets: List<NextSessionTargetUi> = emptyList(),
    onAdvanceWeek: () -> Unit,
    weekAdvancedEvents: Flow<WeekAdvanceUndoPayload> = emptyFlow(),
    onUndoAdvanceWeek: (WeekAdvanceUndoPayload) -> Unit = {},
    onExport: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onSaveMetrics: (Int?, Int?, Float?, Double?) -> Unit,
    onDone: () -> Unit,
    surveySaveState: SurveySaveState = SurveySaveState.IDLE,
    onSurveySaveHandled: () -> Unit = {},
    /** The finished session as stored, so a reopened sheet shows what was saved (R7:LOGIC-007). */
    completedWorkout: PlannedWorkout? = null,
    /** Lige efter "Finish" vises målingerne som eget, valgfrit trin før opsummeringen. */
    askMetricsFirst: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(weekAdvancedEvents) {
        weekAdvancedEvents.collect { payload ->
            val result = snackbarHostState.showSnackbar(
                message = weekAdvancedMessage(payload),
                actionLabel = "Undo",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) onUndoAdvanceWeek(payload)
        }
    }
    var showAdvanceConfirm by rememberSaveable { mutableStateOf(false) }
    var showMetrics by rememberSaveable { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    // Svarene huskes her, så arket åbner forudfyldt og intet går tabt, hvis gemningen fejler.
    var savedAnswers by rememberSaveable(stateSaver = SurveyAnswersSaver) {
        mutableStateOf(storedSurveyAnswers(completedWorkout))
    }
    // Det ventende svar overlever rotation; resultatet ejes af ViewModel'en (K3-02).
    var pendingAnswers by rememberSaveable(stateSaver = SurveyAnswersSaver) {
        mutableStateOf(SurveyAnswers())
    }
    // Trinnet springes over, hvis passet allerede har målinger (fx efter rotation eller genåbning).
    var metricsStepPending by rememberSaveable {
        mutableStateOf(askMetricsFirst && savedAnswers == SurveyAnswers())
    }
    LaunchedEffect(surveySaveState) {
        if (surveySaveState == SurveySaveState.SAVED) {
            savedAnswers = pendingAnswers
            showMetrics = false
            metricsStepPending = false
            onSurveySaveHandled()
        }
    }
    if (metricsStepPending) {
        SessionMetricsStepScreen(
            initial = savedAnswers,
            saveState = surveySaveState,
            onSave = { sleep, stress, rpe, bodyweight ->
                pendingAnswers = SurveyAnswers(
                    sleep, stress, rpe, bodyweight?.let(::formatWeightInput).orEmpty()
                )
                onSaveMetrics(sleep, stress, rpe, bodyweight)
            },
            onSkip = {
                metricsStepPending = false
                onSurveySaveHandled()
            }
        )
        return
    }
    if (showMetrics) {
        PostWorkoutSurveyDialog(
            initial = savedAnswers,
            saveState = surveySaveState,
            onDismiss = {
                showMetrics = false
                onSurveySaveHandled()
            },
            onSubmit = { sleep, stress, rpe, bodyweight ->
                // IL-132: the sheet stays open until the store confirms; a failed save keeps the answers.
                pendingAnswers = SurveyAnswers(
                    sleep, stress, rpe, bodyweight?.let(::formatWeightInput).orEmpty()
                )
                onSaveMetrics(sleep, stress, rpe, bodyweight)
            }
        )
    }

    val effectiveDone = if (isToday) maxOf(weekSessionsDone, 1) else weekSessionsDone
    val isLastSessionInWeek = weekSessionsTotal == 0 || effectiveDone >= weekSessionsTotal
    if (showAdvanceConfirm) {
        activePeriodization?.let { current ->
            AdvancePeriodizationDialog(
                current = current,
                onConfirm = {
                    showAdvanceConfirm = false
                    onAdvanceWeek()
                },
                onDismiss = { showAdvanceConfirm = false }
            )
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { IronLogSnackbarHost(snackbarHostState) },
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding),
                contentAlignment = Alignment.CenterEnd
            ) {
                IconButton(onClick = { showOverflow = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                }
                DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                    DropdownMenuItem(
                        text = { Text("Export CSV") },
                        onClick = {
                            showOverflow = false
                            onExport()
                        }
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = ScreenPadding)
                        .padding(top = 8.dp, bottom = 24.dp)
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
                        height = PrimaryActionHeight,
                        shape = PillShape
                    )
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
        val sessionDate = remember(summary.sessionStartedAt) {
            summary.sessionStartedAt?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                    .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
            }
        }
        val subtitle = listOfNotNull(
            activePeriodization?.programName?.takeIf { isToday && it.isNotBlank() },
            sessionDate
        ).joinToString(" · ")
        val duration = durationTileParts(summary.durationMinutes)
        val durationValue = duration.first
        val durationUnit = duration.second
        val durationFootnote = summary.durationDeltaMinutes?.takeIf { it != 0L }?.let {
            durationDeltaText(it)
        }
        val volumeFootnote = remember(summary) {
            if (summary.volumeDeltaKg == null) null else buildString {
                append(COMPARISON_CAPTION)
                val prev = summary.previousSessionTonnage
                val ratio = if (prev != null && prev > 0.0) summary.totalTonnage / prev else 1.0
                append(when {
                    ratio < PARTIAL_SESSION_VOLUME_RATIO -> " · shorter session"
                    ratio > 1.0f / PARTIAL_SESSION_VOLUME_RATIO -> " · last was shorter"
                    else -> {
                        val pct = ((ratio - 1.0) * 100).roundToInt()
                        if (pct == 0) "" else " · ${if (pct > 0) "+" else "−"}${formatPercent(abs(pct))}"
                    }
                })
            }
        }
        val rpeDeviation = summary.avgSignedRpeDeviation
        val rpeStatus = when {
            !summary.hasRpeData || rpeDeviation == null -> null
            abs(rpeDeviation) < AnalyticsCalculator.RPE_ON_PLAN_BAND -> "on plan"
            rpeDeviation > 0f -> "over"
            else -> "under"
        }
        val rpeText = when {
            rpeDeviation == null -> "—"
            abs(rpeDeviation) < 0.001f -> "±0.0"
            else -> formatSignedRpeDev(rpeDeviation)
        }
        val rpeFootnote = if (summary.hasRpeData) {
            "${formatPercent(summary.rpeCompliancePercent)} of sets on plan"
        } else {
            "no RPE logged"
        }
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollAwareFadeEdgesVertical(
                    color = MaterialTheme.colorScheme.background,
                    canScrollUp = scrollState.canScrollBackward,
                    canScrollDown = scrollState.canScrollForward
                )
                .verticalScroll(scrollState)
                .padding(paddingValues)
                .padding(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    top = 4.dp,
                    bottom = 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            SetStatusShape(
                status = SetStatus.Done,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Workout complete",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        label = "Duration",
                        value = durationValue,
                        unit = durationUnit,
                        footnote = durationFootnote,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StatTile(
                        label = "Volume",
                        value = formatTonnage(summary.totalTonnage),
                        unit = "kg",
                        footnote = volumeFootnote,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        label = "RPE vs plan",
                        value = rpeText,
                        unit = rpeStatus,
                        footnote = rpeFootnote,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StatTile(
                        label = "Sets",
                        value = summary.totalCompletedSets.toString(),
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
            if (nextSessionTargets.isNotEmpty()) {
                NextSessionCard(targets = nextSessionTargets)
            }

                if (heroCardPresent) {
                    val hero = heroName
                    val delta = heroDelta
                    IndustrialSectionCard {
                        Text(
                            "Records",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight(650),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val allTimeForHero = remember(summary, hero) {
                            summary.liftDeltas.firstOrNull { it.name == hero }
                        }
                        val blockBestIsAllTimeBest = allTimeForHero != null &&
                                formatSignedKg(delta) == formatSignedKg(allTimeForHero.deltaKg)
                        Spacer(modifier = Modifier.height(16.dp))

                        val selectionReason = when {
                            delta > 0.0 && isNonTestingPhase -> "New block PR"
                            delta > 0.0 -> "Top gain"
                            else -> "Closest to best"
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (delta > 0.0 && isNonTestingPhase) {
                                        Icon(
                                            imageVector = Lucide.TrendingUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = selectionReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (delta > 0.0 && isNonTestingPhase) MaterialTheme.colorScheme.onTertiaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(hero, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight(650), color = MaterialTheme.colorScheme.onSurface)
                            }
                            KgDeltaChip(
                                text = deltaText,
                                role = if (delta > 0.0) SignalRole.SUCCESS else SignalRole.NEUTRAL
                            )
                        }

                        if (isNonTestingPhase && allTimeForHero != null && !blockBestIsAllTimeBest) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = CardHairline)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "All-time — same lift",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "vs all-time best ${formatSignedKg(allTimeForHero.deltaKg)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }

                        val otherBlockPRs = remember(summary, hero) {
                            summary.blockLiftDeltas.filter { it.deltaKg > 0.0 && it.name != hero }
                        }
                        if (isNonTestingPhase && otherBlockPRs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = CardHairline)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = otherBlockPRs.size.let { n ->
                                    val block = activePeriodization?.blockType?.displayName ?: "block"
                                    if (n == 1) "Another $block PR" else "$n more $block PRs"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            otherBlockPRs.forEachIndexed { index, lift ->
                                if (index > 0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider(color = CardHairline)
                                    Spacer(modifier = Modifier.height(4.dp))
                                } else {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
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
                }
                SessionMetricsRow(answers = savedAnswers, onClick = {
                    onSurveySaveHandled()
                    showMetrics = true
                })
                when {
                    isToday && activePeriodization != null -> IndustrialSectionCard {
                        Text("Periodization", style = MaterialTheme.typography.labelSmall, color = TextBlue)
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isLastSessionInWeek) {
                            IronLogTertiaryButton(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    showAdvanceConfirm = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                height = PrimaryActionHeight,
                                border = ControlBorderStroke,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    text = advanceLabel(activePeriodization),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight(650),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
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
                                        text = "Session $effectiveDone of $weekSessionsTotal this week",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            IronLogTertiaryButton(
                                text = "Advance week early",
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    showAdvanceConfirm = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    isToday -> IndustrialSectionCard {
                        Text(
                            "Status",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextBlue
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No active program",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight(650),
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
                            color = TextBlue
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Past session",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight(650),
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
            }
            }
        }
    }

@Composable
private fun NextSessionCard(targets: List<NextSessionTargetUi>) {
    IndustrialSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Next time",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            Text(
                "written to the program",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        targets.forEachIndexed { index, target ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CardHairline)
                Spacer(modifier = Modifier.height(12.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NextWeightIcon(target = target)
                Text(
                    text = target.exerciseName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                VerdictLine(target = target)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when {
                        weightWasHeld(target) && !target.isRpeMissing -> {
                            Text(
                                text = "Weight held",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        target.isRpeMissing -> {
                            Text(
                                text = "Held — RPE missing on the working set",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        target.verdict == SessionVerdict.REGRESS && target.failureStreak >= 2 -> {
                            Text(
                                text = SHORT_SESSIONS_NOTE,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    nextWeightStart(target)?.let { start ->
                        Text(
                            text = start,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(
                        text = nextWeightLabel(target),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight(800)),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(min = 64.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionMetricsRow(answers: SurveyAnswers, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = CardShape,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                role = Role.Button
                // The "›" is decoration; without a description TalkBack spells it out.
                contentDescription = "Session metrics, optional"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PrimaryActionHeight)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Session metrics",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = (surveySummary(answers) ?: "Sleep, stress, effort, bodyweight · optional") + " ›",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NextWeightIcon(target: NextSessionTargetUi) {
    Icon(
        imageVector = nextWeightIcon(target),
        contentDescription = null,
        tint = nextWeightIconColor(target),
        modifier = Modifier.size(18.dp)
    )
}

/** The arrow follows the weight, not the verdict: a hold can follow a good session. */
internal fun nextWeightIcon(target: NextSessionTargetUi): ImageVector {
    if (!hasKnownStartWeight(target)) return when (target.verdict) {
        SessionVerdict.PROGRESS -> Lucide.ArrowUp
        SessionVerdict.HOLD -> Lucide.Equal
        SessionVerdict.REGRESS -> Lucide.ArrowDown
    }
    return when (target.direction) {
        WeightDirection.UP -> Lucide.ArrowUp
        WeightDirection.SAME -> Lucide.Equal
        WeightDirection.DOWN -> Lucide.ArrowDown
    }
}

/** "102.5 kg × 5": the weight the next session starts at. */
internal fun nextWeightLabel(target: NextSessionTargetUi): String =
    "${formatWeight(target.weight)} kg × ${target.reps}"

/** "100 →" above [nextWeightLabel] when the weight moves; null when it holds or starts unknown. */
internal fun nextWeightStart(target: NextSessionTargetUi): String? {
    val old = target.oldWeight?.takeIf { it > 0.0 } ?: return null
    if (target.direction == WeightDirection.SAME) return null
    return "${formatWeight(old)} →"
}

internal fun weightWasHeld(target: NextSessionTargetUi): Boolean =
    hasKnownStartWeight(target) && target.direction == WeightDirection.SAME

private fun hasKnownStartWeight(target: NextSessionTargetUi): Boolean =
    target.oldWeight != null && target.oldWeight > 0.0

@Composable
private fun nextWeightIconColor(target: NextSessionTargetUi): Color {
    val gained = if (hasKnownStartWeight(target)) {
        target.direction == WeightDirection.UP
    } else {
        target.verdict == SessionVerdict.PROGRESS
    }
    return if (gained) signalPalette(SignalRole.SUCCESS).base
    else MaterialTheme.colorScheme.onSurfaceVariant
}

/** The board puts the warning triangle with the words, not at the head of the row. */
@Composable
private fun VerdictLine(target: NextSessionTargetUi) {
    val color = verdictStatusColor(target.verdict)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (target.verdict == SessionVerdict.REGRESS) {
            Icon(
                imageVector = Lucide.TriangleAlert,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = verdictLabel(target),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** "Progress" / "Hold" / "Reps short · 2nd": the verdict the target was written from. */
internal fun verdictLabel(target: NextSessionTargetUi): String = when (target.verdict) {
    SessionVerdict.PROGRESS -> "Progress"
    SessionVerdict.HOLD -> "Hold"
    // Only RpeAuto counts short sessions in a row, so a zero streak is DoubleProgression.
    SessionVerdict.REGRESS -> if (target.failureStreak <= 0) {
        "Reps short"
    } else {
        "Reps short · ${failureStreakOrdinal(target.failureStreak)}"
    }
}

internal fun failureStreakOrdinal(streak: Int): String {
    val n = streak.coerceAtLeast(1)
    val suffix = if (n % 100 in 11..13) {
        "th"
    } else {
        when (n % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
    return "$n$suffix"
}

@Composable
private fun verdictStatusColor(verdict: SessionVerdict) =
    if (verdict == SessionVerdict.REGRESS) {
        signalPalette(SignalRole.WARNING).base
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
private fun KgDeltaChip(
    text: String,
    role: SignalRole,
    modifier: Modifier = Modifier
) {
    val isPr = role == SignalRole.SUCCESS
    val containerColor = if (isPr) MaterialTheme.colorScheme.tertiaryContainer else signalPalette(role).tint
    val contentColor = if (isPr) MaterialTheme.colorScheme.onTertiaryContainer else signalPalette(role).onTint
    val borderStroke = if (isPr) null else signalPalette(role).border?.let { BorderStroke(1.dp, it) }
    Surface(
        color = containerColor,
        border = borderStroke,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** The survey the finished session already stores; blanks stay blank rather than inventing answers. */
internal fun storedSurveyAnswers(workout: PlannedWorkout?): SurveyAnswers = SurveyAnswers(
    sleep = workout?.sleepQuality,
    stress = workout?.lifeStress,
    rpe = workout?.sessionFatigueRating,
    bodyweight = workout?.bodyweightKg?.let(::formatWeightInput).orEmpty()
)

/** Det gemte svar som én linje ("Sleep 4 · Stress 2 · RPE 8 · 82.5 kg"); null, når intet er besvaret. */
internal fun surveySummary(a: SurveyAnswers): String? = listOfNotNull(
    a.sleep?.let { "Sleep $it" },
    a.stress?.let { "Stress $it" },
    a.rpe?.let { "RPE ${formatRpe(it)}" },
    a.bodyweight.takeIf { it.isNotBlank() }?.let { "$it kg" }
).takeIf { it.isNotEmpty() }?.joinToString(" · ")

internal val SurveyAnswersSaver = listSaver<SurveyAnswers, Any?>(
    save = { listOf(it.sleep, it.stress, it.rpe, it.bodyweight) },
    restore = { SurveyAnswers(it[0] as Int?, it[1] as Int?, it[2] as Float?, it[3] as String) }
)

/** Names where the lifter landed after a week skip, so the snackbar says what Undo reverts. */
internal fun weekAdvancedMessage(payload: WeekAdvanceUndoPayload): String =
    "Now ${payload.newBlockType.displayName} week ${payload.newWeekInBlock}"

private fun formatTonnage(v: Double): String = formatCount(v.roundToInt())

// Basen er forrige samme-dags session (AnalyticsCalculator.kt:200), ikke planen (UI-13).
internal fun durationDeltaText(minutes: Long): String =
    "vs same workout ${if (minutes > 0) "+" else "−"}${abs(minutes)} min"

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    footnote: String? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = CardShape,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (unit != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            if (footnote != null) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}
