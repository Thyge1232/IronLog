package com.example.mymenuapp.ui.screens.training.log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.SetStatus
import com.example.mymenuapp.ui.components.SetStatusShape
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.components.formatWeightInput
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.program.create.AdvancePeriodizationDialog
import com.example.mymenuapp.ui.screens.training.program.create.advanceLabel
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.ControlBorderStroke
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.perform
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

private const val COMPARISON_CAPTION = "vs same workout"
private const val PARTIAL_SESSION_VOLUME_RATIO = 0.5f
private val FLASH_SESSION_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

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
    onAdvanceWeek: (() -> Unit)?,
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
    isHistoricalReplay: Boolean = false,
    askMetricsFirst: Boolean = false
) {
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
    // Søvn, stress og RPE spørges før rapporten, når passet lige er afsluttet (ejer 2026-12-13).
    var showMetrics by rememberSaveable {
        mutableStateOf(askMetricsFirst && storedSurveyAnswers(completedWorkout) == SurveyAnswers())
    }
    var showShareCard by rememberSaveable { mutableStateOf(false) }
    // Svarene huskes her, så arket åbner forudfyldt og intet går tabt, hvis gemningen fejler.
    var savedAnswers by rememberSaveable(completedWorkout?.id, stateSaver = SurveyAnswersSaver) {
        mutableStateOf(storedSurveyAnswers(completedWorkout))
    }
    // Det ventende svar overlever rotation; resultatet ejes af ViewModel'en (K3-02).
    var pendingAnswers by rememberSaveable(completedWorkout?.id, stateSaver = SurveyAnswersSaver) {
        mutableStateOf(SurveyAnswers())
    }
    LaunchedEffect(surveySaveState) {
        if (surveySaveState == SurveySaveState.SAVED) {
            savedAnswers = pendingAnswers
            showMetrics = false
            onSurveySaveHandled()
        }
    }
    if (showMetrics) {
        PostWorkoutSurveyDialog(
            initial = savedAnswers,
            saveState = surveySaveState,
            lastBodyweightKg = summary.lastBodyweightKg,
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
    if (showAdvanceConfirm && onAdvanceWeek != null) {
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
    // Back on the report finishes it instead of dropping the app to the background (UX-037).
    if (!showAdvanceConfirm && !showMetrics && !showShareCard) {
        BackHandler(onBack = onDone)
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { IronLogSnackbarHost(snackbarHostState) },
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
                        .padding(top = 12.dp, bottom = 16.dp)
                ) {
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
        val sessionDate = remember(summary.sessionStartedAt, completedWorkout) {
            val epochMs = summary.sessionStartedAt
            when {
                epochMs != null -> Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
                    .format(FLASH_SESSION_DATE_FORMAT)
                completedWorkout != null -> completedWorkout.scheduledDate.format(FLASH_SESSION_DATE_FORMAT)
                else -> null
            }
        }
        val shareDateFile = remember(summary.sessionStartedAt, completedWorkout) {
            val date = completedWorkout?.scheduledDate
                ?: summary.sessionStartedAt?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                }
            (date ?: java.time.LocalDate.now()).toString()
        }
        val shareTitle = activePeriodization?.programName?.takeIf { it.isNotBlank() }
            ?: completedWorkout?.dayType?.takeIf { it.isNotBlank() }
            ?: "Workout complete"
        if (showShareCard) {
            val context = LocalContext.current
            val shareScope = rememberCoroutineScope()
            val graphicsLayer = rememberGraphicsLayer()
            IronLogBottomSheet(
                onDismissRequest = { showShareCard = false },
                header = {
                    IronLogSheetHeader(
                        onClose = { showShareCard = false },
                        icon = Lucide.Share2,
                        closeContentDescription = "Close share card"
                    ) {
                        Text("Share workout card")
                    }
                },
                footer = {
                    IronLogPrimaryButton(
                        text = "Share image",
                        onClick = {
                            shareScope.launch {
                                val bitmap = graphicsLayer.toImageBitmap()
                                shareBitmapAsCard(context, bitmap, shareDateFile)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight,
                        shape = PillShape
                    )
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }
                ) {
                    PostSessionShareCard(
                        summary = summary,
                        workoutTitle = shareTitle,
                        dateLabel = sessionDate.orEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
        val rpeText = when {
            rpeDeviation == null -> "—"
            abs(rpeDeviation) < 0.001f -> "±0.0"
            else -> formatSignedRpeDev(rpeDeviation)
        }
        val rpeFootnote = if (summary.hasRpeData) {
            rpeOnPlanFootnote(summary.rpeCompliancePercent)
        } else {
            "no RPE logged"
        }
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .scrollAwareFadeEdgesVertical(
                    color = MaterialTheme.colorScheme.background,
                    canScrollUp = { scrollState.canScrollBackward },
                    canScrollDown = { scrollState.canScrollForward }
                )
                .verticalScroll(scrollState)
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
                style = MaterialTheme.typography.displaySmall,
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
                val density = LocalDensity.current
                val containerSize = LocalWindowInfo.current.containerSize
                val config = LocalConfiguration.current
                val widthDp = with(density) { containerSize.width.toDp() }
                    .takeIf { it > 0.dp } ?: config.screenWidthDp.dp
                val stackStatTiles = density.fontScale >= 1.7f || widthDp < 340.dp
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (stackStatTiles) {
                        StatTile(
                            label = "Duration",
                            value = durationValue,
                            unit = durationUnit,
                            footnote = durationFootnote,
                            modifier = Modifier.fillMaxWidth()
                        )
                        StatTile(
                            label = "Volume",
                            value = formatTonnage(summary.totalTonnage),
                            unit = "kg",
                            footnote = volumeFootnote,
                            modifier = Modifier.fillMaxWidth()
                        )
                        StatTile(
                            label = "RPE vs plan",
                            value = rpeText,
                            footnote = rpeFootnote,
                            modifier = Modifier.fillMaxWidth()
                        )
                        StatTile(
                            label = "Sets",
                            value = summary.totalCompletedSets.toString(),
                            footnote = setsTileFootnote(summary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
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
                                footnote = rpeFootnote,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            StatTile(
                                label = "Sets",
                                value = summary.totalCompletedSets.toString(),
                                footnote = setsTileFootnote(summary),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                    if (expectsLowerVolumeNote(activePeriodization, summary)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                Lucide.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lower volume expected in " +
                                    (activePeriodization?.blockType?.displayName ?: "this block"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (heroCardPresent) {
                    RecordsCard(
                        summary = summary,
                        hero = heroName,
                        delta = heroDelta,
                        isNonTestingPhase = isNonTestingPhase,
                        activePeriodization = activePeriodization
                    )
                } else if (summary.totalCompletedSets > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            Lucide.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "First session — nothing to compare yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val showPeriodizationCard = !isHistoricalReplay && onAdvanceWeek != null
                // UX-001: på rotationens sidste pas står fremryknings-knappen over NextSessionCard, ikke nederst.
                if (showPeriodizationCard && isToday && isLastSessionInWeek) {
                    activePeriodization?.let { current ->
                        PeriodizationCard(
                            current = current,
                            isLastSessionInWeek = true,
                            sessionsDone = effectiveDone,
                            sessionsTotal = weekSessionsTotal,
                            onAdvanceClick = { showAdvanceConfirm = true }
                        )
                    }
                }
                if (nextSessionTargets.isNotEmpty()) {
                    NextSessionCard(targets = nextSessionTargets)
                }
                SessionMetricsRow(answers = savedAnswers, onClick = {
                    onSurveySaveHandled()
                    showMetrics = true
                })
                when {
                    !showPeriodizationCard -> Unit

                    // UX-001: sidste pas viser kortet ovenfor; grenen her er tom for det tilfælde.
                    isToday && activePeriodization != null && isLastSessionInWeek -> Unit

                    isToday && activePeriodization != null -> activePeriodization?.let { current ->
                        PeriodizationCard(
                            current = current,
                            isLastSessionInWeek = false,
                            sessionsDone = effectiveDone,
                            sessionsTotal = weekSessionsTotal,
                            onAdvanceClick = { showAdvanceConfirm = true }
                        )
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
                            "Program does not advance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val nowMillis = remember { System.currentTimeMillis() }
                if (backupNeedsAttention(lastBackupAt, nowMillis)) {
                    Surface(
                        color = CardContainer,
                        shape = CardShape,
                        border = CardDefaultBorder,
                        shadowElevation = CardShadowElevation,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BackupAgeLine(
                            lastBackupAt = lastBackupAt,
                            onBackup = onNavigateToBackup,
                            nowMillis = nowMillis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
                val exportHaptic = LocalHapticFeedback.current
                FlowRow(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IronLogSecondaryButton(
                        text = "Share card",
                        icon = Lucide.Share2,
                        onClick = { showShareCard = true }
                    )
                    TextButton(
                        onClick = {
                            exportHaptic.perform(TouchRole.TICK)
                            onExport()
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Icon(
                            imageVector = Lucide.Share2,
                            contentDescription = null,
                            tint = TextBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export CSV",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodizationCard(
    current: ProgramPeriodization,
    isLastSessionInWeek: Boolean,
    sessionsDone: Int,
    sessionsTotal: Int,
    onAdvanceClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val advance = {
        haptic.perform(TouchRole.TICK)
        onAdvanceClick()
    }
    IndustrialSectionCard {
        Text(
            text = "${current.blockType.displayName} · week " +
                "${current.weekInBlock.coerceAtMost(current.blockType.maxWeeks)} of ${current.blockType.maxWeeks}",
            style = MaterialTheme.typography.labelSmall,
            color = TextBlue,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (isLastSessionInWeek) {
            IronLogTertiaryButton(
                onClick = advance,
                modifier = Modifier.fillMaxWidth(),
                height = PrimaryActionHeight,
                border = ControlBorderStroke,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = advanceLabel(current),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    Lucide.ArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = PillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Lucide.Calendar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Session $sessionsDone of $sessionsTotal this week",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            IronLogTertiaryButton(
                text = "Advance week early",
                onClick = advance,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    footnote: String? = null
) {
    Surface(
        color = CardContainer,
        shape = CardShape,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation,
        modifier = modifier.semantics(mergeDescendants = true) {}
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
                    style = IronLogHeroValue,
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

private const val EXPLAINED_VOLUME_DROP = 0.05

/** Only an expected, material drop in the block's own multiplier earns the note (LOGIC-029). */
internal fun expectsLowerVolumeNote(
    periodization: ProgramPeriodization?,
    summary: AnalyticsCalculator.SessionSummary
): Boolean {
    val current = periodization ?: return false
    val block = current.blockType
    if (!block.expectsLowerVolume) return false
    val delta = summary.volumeDeltaKg ?: return false
    if (delta >= 0.0) return false
    val previous = summary.previousSessionTonnage?.takeIf { it > 0.0 } ?: return false
    // Same cutoff as the volume footnote: an interrupted session is already explained as shorter.
    if (summary.totalTonnage / previous < PARTIAL_SESSION_VOLUME_RATIO) return false
    if (abs(delta) / previous < EXPLAINED_VOLUME_DROP) return false
    val currentMultiplier = block.weekConfig(current.weekInBlock).volumeMultiplier
    return currentMultiplier < previousWeekMultiplier(block, current.weekInBlock) - 1e-6f
}

/** The multiplier the comparison session was prescribed at: last week, or the block before this one. */
private fun previousWeekMultiplier(block: BlockType, weekInBlock: Int): Float {
    if (weekInBlock > 1) return block.weekConfig(weekInBlock - 1).volumeMultiplier
    val previousBlock = BlockType.entries.firstOrNull { it.nextBlock() == block } ?: block
    return previousBlock.weekConfig(previousBlock.maxWeeks).volumeMultiplier
}
