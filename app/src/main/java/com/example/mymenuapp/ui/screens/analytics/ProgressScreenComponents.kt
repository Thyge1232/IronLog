package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.domain.ai.E1rmTrendCalculator
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.TouchRole
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.perform
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.signalPalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun PersonalRecordsCard(prs: List<PrRow>, span: String, onOpenDetail: (Long, String) -> Unit) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // recentPrs har alle øvelser; PR-mærket kun hvor sættet også er all-time rekord (#112).
            val caption = if (span == "all time") "best set · all time" else "best set · last $span"
            SectionHeader(title = "Best this period", caption = caption)
            if (prs.isEmpty()) {
                // Kun løftede sæt i 1–12 reps tæller: 0 kg og højrep forsvinder ellers uset (LOGIC-022).
                EmptySectionText("No sets in 1\u201312 reps with load this period")
            } else {
                prs.forEach { pr -> RecordRow(pr, onClick = { onOpenDetail(pr.exerciseId, pr.exerciseName) }) }
            }
        }
    }
}

@Composable
internal fun RecordRow(pr: PrRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = "Open ${pr.exerciseName} details", onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pr.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (pr.isRecord) RecordBadge()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatWeight(pr.weight)}\u00A0kg × ${pr.reps}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                val maxDateSize = MaterialTheme.typography.bodySmall.fontSize
                val minDateSize = ironLogScaleIndependentFloor(10f, maxDateSize)
                Text(
                    text = pr.date.format(PROGRESS_DATE_FORMAT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = minDateSize, maxFontSize = maxDateSize)
                )
            }
        }
        Icon(
            imageVector = Lucide.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

// Tavlens PR-mærke: 12-takket burst, poly(12, 0.1, 0, 17) i 40-enheders viewBox (DESIGN.md:295).
private const val PrBurstLobes = 12
private const val PrBurstAmplitude = 0.1f
private const val PrBurstBaseRatio = 17f / 20f
private const val PrBurstSegments = 96
private val TwoPi = (2 * PI).toFloat()

private val PrBurstShape = GenericShape { size, _ ->
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val baseRadius = size.minDimension / 2f * PrBurstBaseRatio
    for (segment in 0 until PrBurstSegments) {
        val angle = segment.toFloat() / PrBurstSegments * TwoPi
        val radius = baseRadius * (1f + PrBurstAmplitude * cos(PrBurstLobes * angle))
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        if (segment == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
internal fun RecordBadge() {
    Surface(
        shape = PrBurstShape,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.semantics { contentDescription = "Personal record" }
    ) {
        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            val maxBadgeSize = MaterialTheme.typography.bodySmall.fontSize
            val minBadgeSize = ironLogScaleIndependentFloor(8f, maxBadgeSize)
            Text(
                text = "PR",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onTertiary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                autoSize = TextAutoSize.StepBased(minFontSize = minBadgeSize, maxFontSize = maxBadgeSize)
            )
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun WholeBodyStats(
    frequency: TrainingFrequency?,
    relativeStrength: RelativeStrengthTrend,
    hardSets: Int?,
    span: String,
    onOpenBodyweightSheet: () -> Unit,
    avgRpe: Float? = null,
    streakWeeks: Int = 0
) {
    val sessions = frequency?.takeIf { it.hasData }
    val weighIns = relativeStrength.weighInY

    val sessionsTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Sessions",
            value = sessions?.sessions?.toString() ?: "—",
            sub = sessions?.takeIf { !it.tooShortToRate }?.let { String.format(Locale.US, "%.1f / week", it.sessionsPerWeek) },
            modifier = m
        )
    }
    val hardSetsTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Hard sets",
            value = "—",
            animatedIntTarget = hardSets,
            valueDescription = hardSets?.toString(),
            sub = "RPE ≥ ${formatRpe(HardSetConstants.RPE_THRESHOLD)} or unrated",
            modifier = m
        )
    }
    val latestKg = relativeStrength.latestWeighInKg
    val bodyweightTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Bodyweight",
            value = latestKg?.let { formatComputedKg(it.toDouble()) } ?: "—",
            valueUnit = if (latestKg != null) "\u00A0kg" else null,
            sub = if (weighIns.isEmpty()) "Tap to log" else bodyweightSub(weighIns),
            modifier = m,
            onClick = onOpenBodyweightSheet
        )
    }
    val effortStreakTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Avg RPE",
            value = avgRpe?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
            sub = "$streakWeeks wk streak",
            modifier = m
        )
    }

    if (LocalDensity.current.fontScale >= KPI_STACK_FONT_SCALE) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sessionsTile(Modifier.fillMaxWidth())
            hardSetsTile(Modifier.fillMaxWidth())
            bodyweightTile(Modifier.fillMaxWidth())
            effortStreakTile(Modifier.fillMaxWidth())
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                sessionsTile(Modifier.weight(1f).fillMaxHeight())
                hardSetsTile(Modifier.weight(1f).fillMaxHeight())
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                bodyweightTile(Modifier.weight(1f).fillMaxHeight())
                effortStreakTile(Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

private const val KPI_STACK_FONT_SCALE = 1.5f

@Composable
internal fun KpiTile(
    label: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier,
    valueUnit: String? = null,
    valueDescription: String? = null,
    animatedIntTarget: Int? = null,
    onClick: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = CardContainer,
        border = if (isDark) null else BorderStroke(1.dp, CardHairline),
        shadowElevation = CardShadowElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button, onClickLabel = "Log bodyweight", onClick = onClick)
                    } else Modifier
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val maxLabelSize = MaterialTheme.typography.labelMedium.fontSize
            val floorSize = ironLogScaleIndependentFloor(10f, maxLabelSize)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    autoSize = TextAutoSize.StepBased(minFontSize = floorSize, maxFontSize = maxLabelSize),
                    modifier = Modifier.weight(1f)
                )
                if (onClick != null) {
                    Surface(
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Lucide.Plus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            Row {
                KpiValueText(
                    value = value,
                    animatedIntTarget = animatedIntTarget,
                    valueDescription = valueDescription,
                    modifier = Modifier.alignByBaseline().weight(1f, fill = false)
                )
                if (valueUnit != null) {
                    Text(
                        text = valueUnit,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight(500),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
            if (sub != null) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight(500),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KpiValueText(
    value: String,
    animatedIntTarget: Int? = null,
    valueDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val displayed = if (animatedIntTarget != null) {
        Math.round(animatedCountUp(animatedIntTarget.toFloat())).toString()
    } else {
        value
    }
    val maxValueSize = IronLogHeroValue.fontSize
    val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
    Text(
        text = displayed,
        style = IronLogHeroValue,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = minValueSize, maxFontSize = maxValueSize),
        modifier = if (valueDescription != null) {
            modifier.semantics { contentDescription = valueDescription }
        } else {
            modifier
        }
    )
}

/** The chip's calendar span in words, so a caption never names 26 or 52 weeks for 6M/1Y (K4-01). */
internal fun chartPeriodSpanLabel(period: ChartPeriod): String = when (period) {
    ChartPeriod.LAST_4_WEEKS -> "4 weeks"
    ChartPeriod.LAST_12_WEEKS -> "12 weeks"
    ChartPeriod.LAST_6_MONTHS -> "6 months"
    ChartPeriod.LAST_YEAR -> "1 year"
    ChartPeriod.ALL -> "all time"
}

/** The button names the chip the lifter picked, so "6M" never reads as "26 weeks". */
internal fun coachCtaLabel(period: ChartPeriod): String =
    "Ask the coach · ${chartPeriodSpanLabel(period)}"

/** The chip's calendar span; 6M and 1Y are months, not 26/52 weeks (R5:LOGIC-017). */
internal fun chartPeriodRange(period: ChartPeriod, today: LocalDate): Pair<LocalDate, LocalDate> {
    val from = when (period) {
        ChartPeriod.LAST_6_MONTHS -> today.minusMonths(6)
        ChartPeriod.LAST_YEAR -> today.minusYears(1)
        ChartPeriod.ALL -> ALL_HISTORY_START_DATE
        else -> today.minusWeeks(period.weeks.toLong())
    }
    return from to today
}

@Composable
internal fun CoachCta(
    period: ChartPeriod,
    today: LocalDate,
    exerciseIds: List<Long>,
    onNavigateToAiExport: (fromDate: LocalDate, toDate: LocalDate, exerciseIds: List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    customRange: Pair<LocalDate, LocalDate>? = null
) {
    val label = if (customRange != null) {
        "Ask the coach \u00B7 ${windowSpanLabel(period, customRange)}"
    } else {
        coachCtaLabel(period)
    }
    IronLogSecondaryButton(
        text = label,
        onClick = {
            val (fromDate, toDate) = customRange ?: chartPeriodRange(period, today)
            onNavigateToAiExport(fromDate, toDate, exerciseIds)
        },
        modifier = modifier.fillMaxWidth(),
        height = SecondaryActionHeight,
        shape = PillShape
    )
}

@Composable
internal fun EmptySectionText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

internal fun bodyweightSub(weighIns: List<Float>): String? =
    if (weighIns.size >= 2) formatDeltaKg(weighIns.last() - weighIns.first()) else null

/** Hvad den relative kolonne kan vise: kun et sæt uden vejning må bede om en vejning (LOGIC-021). */
internal enum class RelativeRowState { LOADED, MISSING_BODYWEIGHT, NO_SETS }

internal fun relativeRowState(row: KeyLiftRow): RelativeRowState = when {
    row.relativeTrend.series.isNotEmpty() -> RelativeRowState.LOADED
    row.trend.series.isNotEmpty() -> RelativeRowState.MISSING_BODYWEIGHT
    else -> RelativeRowState.NO_SETS
}

/** Synced to displayed rounded delta (#145.5): > 0 is tertiary green, <= 0 neutral gray (never error red). */
internal fun deltaSignalRole(
    delta: Float,
    @Suppress("UNUSED_PARAMETER") isFlat: Boolean = false,
    isRelativeStrength: Boolean = false
): SignalRole {
    val rounded = if (isRelativeStrength) Math.round(delta * 100f) else Math.round(delta)
    return if (rounded > 0) SignalRole.SUCCESS else SignalRole.NEUTRAL
}

/** Delta i kg: "0.0\u00A0kg" ved nul, ellers fortegn med ægte minus (#144.7). */
internal fun formatDeltaKg(delta: Float): String =
    if (formatComputedKg(kotlin.math.abs(delta).toDouble()) == "0.0") "0.0\u00A0kg"
    else formatSignedKg(delta.toDouble()).replace(" kg", "\u00A0kg")

/** e1RM-delta i hele kg: eksakt taldelta ("+4 kg", "−2 kg", "0 kg") uden "±0" (#144.7). */
internal fun formatDeltaE1rmKg(delta: Float): String {
    val rounded = Math.round(delta)
    val magnitude = Math.abs(rounded)
    return when {
        magnitude == 0 -> "0\u00A0kg"
        rounded > 0 -> "+$magnitude\u00A0kg"
        else -> "\u2212$magnitude\u00A0kg"
    }
}

/** Eksakt taldelta også inden for støjbåndet (#144.7); støjbåndet styres af neutral farve. */
@Suppress("UNUSED_PARAMETER")
internal fun formatTrendDeltaKg(delta: Float, isFlat: Boolean = false): String =
    formatDeltaE1rmKg(delta)

/** Eksakt ×BW-delta med ægte minus og "0.00×BW" ved nul (#144.7). */
@Suppress("UNUSED_PARAMETER")
internal fun formatTrendDeltaXbw(delta: Float, isFlat: Boolean = false): String {
    val hundredths = Math.round(delta * 100f)
    val magnitude = Math.abs(hundredths) / 100.0
    return when {
        hundredths == 0 -> "0.00\u00D7BW"
        hundredths > 0 -> String.format(Locale.US, "+%.2f\u00D7BW", magnitude)
        else -> String.format(Locale.US, "\u2212%.2f\u00D7BW", magnitude)
    }
}

internal fun formatE1rm(value: Float): String = String.format(Locale.US, "%.0f", value)

/** Minimum y-spænd (±3% af midtpunktet = 6% total), så 0–1% støj vises roligt fladt (#144.7). */
internal const val SPARKLINE_MIN_SPAN_RATIO = 0.06f

/** Egen skala pr. løft med procentbaseret minimum y-spænd (#68, #144.7); flad serie ligger på midten. */
internal fun sparklineFractions(series: List<Float>): List<Float> {
    val minValue = series.minOrNull() ?: return emptyList()
    val maxValue = series.maxOrNull() ?: return emptyList()
    val mid = (minValue + maxValue) / 2f
    val dataSpan = maxValue - minValue
    val minSpan = kotlin.math.abs(mid) * SPARKLINE_MIN_SPAN_RATIO
    val effectiveSpan = maxOf(dataSpan, minSpan)
    if (dataSpan <= 0f || effectiveSpan <= 0f) return series.map { 0.5f }
    val low = mid - effectiveSpan / 2f
    return series.map { ((it - low) / effectiveSpan).coerceIn(0f, 1f) }
}

internal val PROGRESS_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/** Sand når serien ligger inden for E1rmTrendCalculators støjbånd (flad trend, #144.7). */
internal fun sparklineIsFlat(series: List<Float>): Boolean {
    val trend = E1rmTrendCalculator.of(series.map { it.toDouble() }) ?: return true
    return trend.direction == E1rmTrendCalculator.Direction.FLAT
}

/** True kun ved positivt afrundet endpoint-delta (#145.5); nul og nedgang er altid neutral. */
internal fun sparklineIsGain(
    series: List<Float>,
    isRelativeStrength: Boolean = false
): Boolean {
    if (series.size < 2) return false
    val endpointDelta = series.last() - series.first()
    val rounded = if (isRelativeStrength) Math.round(endpointDelta * 100f) else Math.round(endpointDelta)
    return rounded > 0
}

/** Startværdi for tal-optælling: første visning tæller fra 0, senere fra forrige værdi. */
internal fun countUpStart(previousTarget: Float?): Float = previousTarget ?: 0f

/** Afgør om en sparkline skal tegnes ind: kun når serien ikke allerede er tegnet. */
internal fun sparklineShouldAnimate(playedHash: Int?, seriesHash: Int): Boolean = playedHash != seriesHash

/** Tæller op til [target] (~400 ms); første gang fra 0, ved ændring fra forrige værdi. */
@Composable
internal fun animatedCountUp(target: Float): Float {
    if (!motionEnabled()) return target
    var previous by rememberSaveable { mutableStateOf<Float?>(null) }
    val anim = remember { Animatable(countUpStart(previous)) }
    LaunchedEffect(target) {
        previous = target
        anim.animateTo(target, tween(400, easing = FastOutSlowInEasing))
    }
    return anim.value
}

@Composable
internal fun E1rmSparkline(
    series: List<Float>,
    modifier: Modifier = Modifier,
    isRelativeStrength: Boolean = false
) {
    if (series.isEmpty()) return
    val isGain = sparklineIsGain(series, isRelativeStrength)
    val gainColor = MaterialTheme.colorScheme.tertiary
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant
    val trendColor = if (isGain) gainColor else neutralColor
    val hasRoundedPeakAboveBaseline = series.size >= 2 && series.any { point ->
        val diff = point - series.first()
        if (isRelativeStrength) Math.round(diff * 100f) > 0 else Math.round(diff) > 0
    }
    val upperColor = if (!isGain && !hasRoundedPeakAboveBaseline) neutralColor else gainColor
    val outlineColor = MaterialTheme.colorScheme.outline
    val density = LocalDensity.current
    val dashEffect = remember(density) {
        with(density) {
            PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        }
    }
    val description = if (isRelativeStrength) {
        String.format(Locale.US, "Relative strength %.2f×BW to %.2f×BW", series.first(), series.last())
    } else {
        "e1RM ${formatE1rm(series.first())} to ${formatE1rm(series.last())}\u00A0kg"
    }
    val hash = series.hashCode()
    var playedHash by rememberSaveable { mutableStateOf<Int?>(null) }
    val animate = motionEnabled() && sparklineShouldAnimate(playedHash, hash)
    val progress = remember(hash) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(hash) {
        val run = animate
        playedHash = hash
        if (run) progress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }
    Spacer(
        modifier = modifier
            .semantics { contentDescription = description }
            .drawWithCache {
                val fractions = sparklineFractions(series)
                if (fractions.isEmpty()) {
                    return@drawWithCache onDrawBehind {}
                }
                val pad = 3.dp.toPx()
                val usableWidth = (size.width - pad * 2).coerceAtLeast(0f)
                val usableHeight = (size.height - pad * 2).coerceAtLeast(0f)
                val stepX = if (fractions.size > 1) usableWidth / (fractions.size - 1) else 0f
                val points = fractions.mapIndexed { index, fraction ->
                    val x = if (fractions.size > 1) pad + index * stepX else size.width / 2f
                    Offset(x, pad + (1f - fraction) * usableHeight)
                }
                val dotRadius = 2.5.dp.toPx()
                val lastPoint = points.last()
                if (points.size <= 1) {
                    onDrawBehind {
                        if (progress.value >= 1f) {
                            drawCircle(color = trendColor, radius = dotRadius, center = lastPoint)
                        }
                    }
                } else {
                    val baselineY = points.first().y
                    val baselineStrokeWidth = 1.dp.toPx()
                    val fillPath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, baselineY)
                        lineTo(points.first().x, baselineY)
                        close()
                    }
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val stroke = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    val bottomY = pad + usableHeight
                    val lossBrush = if (bottomY > baselineY) {
                        Brush.verticalGradient(
                            colors = listOf(neutralColor.copy(alpha = 0f), neutralColor.copy(alpha = 0.32f)),
                            startY = baselineY,
                            endY = bottomY
                        )
                    } else null
                    val upperBrush = if (baselineY > pad) {
                        Brush.verticalGradient(
                            colors = listOf(upperColor.copy(alpha = 0.32f), upperColor.copy(alpha = 0f)),
                            startY = pad,
                            endY = baselineY
                        )
                    } else null
                    onDrawBehind {
                        val p = progress.value
                        if (p >= 1f) {
                            drawLine(
                                color = outlineColor,
                                start = Offset(pad, baselineY),
                                end = Offset(size.width - pad, baselineY),
                                strokeWidth = baselineStrokeWidth,
                                pathEffect = dashEffect
                            )
                        }
                        // Flad trend er helt neutral; ellers over startlinjen = tertiary, under = onSurfaceVariant (#110, #144.7).
                        clipRect(right = pad + usableWidth * p) {
                            clipRect(top = baselineY, bottom = size.height) {
                                if (lossBrush != null) {
                                    drawPath(path = fillPath, brush = lossBrush)
                                }
                                drawPath(path = linePath, color = neutralColor, style = stroke)
                            }
                            clipRect(top = 0f, bottom = baselineY) {
                                if (upperBrush != null) {
                                    drawPath(path = fillPath, brush = upperBrush)
                                }
                                drawPath(path = linePath, color = upperColor, style = stroke)
                            }
                        }
                        if (p >= 1f) {
                            drawCircle(color = trendColor, radius = dotRadius, center = lastPoint)
                        }
                    }
                }
            }
    )
}

internal fun windowSpanLabel(
    period: ChartPeriod,
    customRange: Pair<LocalDate, LocalDate>?
): String = if (customRange != null) {
    "${customRange.first.format(PROGRESS_DATE_FORMAT)} \u2013 ${customRange.second.format(PROGRESS_DATE_FORMAT)}"
} else {
    chartPeriodSpanLabel(period)
}

@Composable
internal fun VolumeOverviewBanner(
    rows: List<MuscleVolumeProgressRow>,
    onOpenVolumeLens: () -> Unit
) {
    val onTargetCount = rows.count { it.status == VolumeRowStatus.IN_BAND }
    val summary = if (rows.isEmpty()) {
        "Weekly sets vs. targets"
    } else {
        "$onTargetCount of ${rows.size} muscles in band"
    }
    ProgressCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "View Volume lens",
                    onClick = onOpenVolumeLens
                )
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Volume on-target",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun VolumeLensSection(
    rows: List<MuscleVolumeProgressRow>,
    span: String
) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(
                title = "Volume on-target",
                caption = "logged sets/wk vs. target \u00B7 $span"
            )
            if (rows.isEmpty()) {
                EmptySectionText("No muscle targets configured")
            } else {
                rows.forEach { row ->
                    MuscleVolumeProgressRowItem(row)
                }
            }
        }
    }
}

@Composable
private fun MuscleVolumeProgressRowItem(row: MuscleVolumeProgressRow) {
    val signal = MaterialTheme.colorScheme.signalPalette
    val statusRole = when (row.status) {
        VolumeRowStatus.IN_BAND -> SignalRole.SUCCESS
        VolumeRowStatus.OVER -> SignalRole.WARNING
        VolumeRowStatus.UNDER -> SignalRole.NEUTRAL
    }
    val statusLabel = when (row.status) {
        VolumeRowStatus.IN_BAND -> "On target"
        VolumeRowStatus.OVER -> "Above band"
        VolumeRowStatus.UNDER -> "Below target"
    }
    val barColor = when (row.status) {
        VolumeRowStatus.IN_BAND -> signal.accent(SignalRole.SUCCESS)
        VolumeRowStatus.OVER -> signal.accent(SignalRole.WARNING)
        VolumeRowStatus.UNDER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val ratio = (row.loggedSetsPerWeek.toFloat() / row.targetWeeklySets.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = row.muscleGroup.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = signal.accent(statusRole),
                maxLines = 1
            )
            Text(
                text = "${row.loggedSetsPerWeek} / ${row.targetWeeklySets} sets/wk",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(PillShape)
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .clip(PillShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
internal fun BodyAndRecoveryLensSection(
    relativeStrength: RelativeStrengthTrend,
    bodyweightTrend: List<BodyweightTrendPoint>,
    recoverySummary: RecoveryTrendSummary,
    span: String,
    onOpenBodyweightSheet: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ProgressCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeader(title = "Bodyweight", caption = "7d rolling average \u00B7 $span")
                    }
                    IronLogSecondaryButton(
                        text = "Log weight",
                        onClick = onOpenBodyweightSheet,
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    )
                }
                val latestKg = relativeStrength.latestWeighInKg
                val deltaText = bodyweightSub(relativeStrength.weighInY)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = latestKg?.let { "${formatComputedKg(it.toDouble())}\u00A0kg" } ?: "—",
                        style = IronLogHeroValue,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (deltaText != null) {
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight(650),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                if (bodyweightTrend.size >= 2) {
                    Bodyweight7dTrendChart(points = bodyweightTrend)
                } else {
                    EmptySectionText("Log at least 2 weigh-ins in this window for the 7d trend")
                }
            }
        }

        if (recoverySummary.checkIns.isNotEmpty()) {
            ProgressCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Recovery check-ins",
                        caption = "${recoverySummary.checkIns.size} logged \u00B7 $span"
                    )
                    RecoveryMetricRow(
                        label = "Sleep quality",
                        averageText = recoverySummary.avgSleep?.let {
                            String.format(Locale.US, "%.1f / 5", it)
                        } ?: "—",
                        count = recoverySummary.checkIns.count { it.sleepQuality != null }
                    )
                    RecoveryMetricRow(
                        label = "Life stress",
                        averageText = recoverySummary.avgStress?.let {
                            String.format(Locale.US, "%.1f / 5", it)
                        } ?: "—",
                        count = recoverySummary.checkIns.count { it.lifeStress != null }
                    )
                    RecoveryMetricRow(
                        label = "Session fatigue",
                        averageText = recoverySummary.avgSessionFatigue?.let {
                            String.format(Locale.US, "%.1f / 10", it)
                        } ?: "—",
                        count = recoverySummary.checkIns.count { it.sessionFatigueRating != null }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecoveryMetricRow(
    label: String,
    averageText: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "$count check-ins",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Text(
            text = averageText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun Bodyweight7dTrendChart(points: List<BodyweightTrendPoint>) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    var chartWidthPx by remember { mutableIntStateOf(0) }
    val activeIndex = selectedIndex ?: (points.size - 1)
    val activePoint = points[activeIndex]
    val rawDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val trendColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    val selectionRingColor = MaterialTheme.colorScheme.surface
    val padPx = with(density) { 8.dp.toPx() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatComputedKg(activePoint.trendKg.toDouble())}\u00A0kg 7d avg",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = trendColor,
                maxLines = 1
            )
            Text(
                text = "${activePoint.date.format(PROGRESS_DATE_FORMAT)} \u00B7 ${formatComputedKg(activePoint.rawKg.toDouble())}\u00A0kg raw",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .onSizeChanged { chartWidthPx = it.width }
                .semantics {
                    contentDescription = "Bodyweight 7-day trend chart with ${points.size} weigh-ins"
                    stateDescription = "${activePoint.date.format(PROGRESS_DATE_FORMAT)}: ${formatComputedKg(activePoint.trendKg.toDouble())} kg 7d avg"
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = activeIndex.toFloat(),
                        range = 0f..(points.size - 1).toFloat(),
                        steps = (points.size - 2).coerceAtLeast(0)
                    )
                    setProgress { target ->
                        val nextIdx = target.roundToInt().coerceIn(0, points.lastIndex)
                        if (selectedIndex != nextIdx) {
                            selectedIndex = nextIdx
                        }
                        true
                    }
                }
                .pointerInput(points, chartWidthPx) {
                    detectTapGestures { offset ->
                        val idx = nearestPointIndex(offset.x, size.width.toFloat(), padPx, points.size)
                        haptic.perform(TouchRole.TICK)
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
                .pointerInput(points, chartWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val idx = nearestPointIndex(offset.x, size.width.toFloat(), padPx, points.size)
                            if (selectedIndex != idx) {
                                haptic.perform(TouchRole.TICK)
                                selectedIndex = idx
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            val idx = nearestPointIndex(change.position.x, size.width.toFloat(), padPx, points.size)
                            if (selectedIndex != idx) {
                                haptic.perform(TouchRole.TICK)
                                selectedIndex = idx
                            }
                        }
                    )
                }
                .drawWithCache {
                    val minVal = points.minOf { minOf(it.rawKg, it.trendKg) }
                    val maxVal = points.maxOf { maxOf(it.rawKg, it.trendKg) }
                    val span = (maxVal - minVal).coerceAtLeast(1.0f)
                    val low = minVal - span * 0.1f
                    val high = maxVal + span * 0.1f
                    val fullSpan = (high - low).coerceAtLeast(1.0f)
                    val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padPx * 2f).coerceAtLeast(1f)
                    val stepX = if (points.size > 1) usableW / (points.size - 1) else 0f
                    val rawOffsets = points.mapIndexed { idx, p ->
                        val x = padPx + idx * stepX
                        val y = padPx + (1f - ((p.rawKg - low) / fullSpan)) * usableH
                        Offset(x, y)
                    }
                    val trendOffsets = points.mapIndexed { idx, p ->
                        val x = padPx + idx * stepX
                        val y = padPx + (1f - ((p.trendKg - low) / fullSpan)) * usableH
                        Offset(x, y)
                    }
                    val trendPath = Path().apply {
                        moveTo(trendOffsets.first().x, trendOffsets.first().y)
                        trendOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val lineStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val gridStroke = 1.dp.toPx()
                    val rawRadius = 3.dp.toPx()
                    val selectedRadius = 5.dp.toPx()
                    onDrawBehind {
                        drawLine(
                            color = gridColor,
                            start = Offset(padPx, padPx + usableH / 2f),
                            end = Offset(size.width - padPx, padPx + usableH / 2f),
                            strokeWidth = gridStroke
                        )
                        rawOffsets.forEach { dot ->
                            drawCircle(color = rawDotColor, radius = rawRadius, center = dot)
                        }
                        drawPath(path = trendPath, color = trendColor, style = lineStroke)
                        val selIdx = selectedIndex
                        if (selIdx != null && selIdx in trendOffsets.indices) {
                            val pt = trendOffsets[selIdx]
                            drawLine(
                                color = trendColor.copy(alpha = 0.35f),
                                start = Offset(pt.x, padPx),
                                end = Offset(pt.x, size.height - padPx),
                                strokeWidth = gridStroke
                            )
                            drawCircle(color = selectionRingColor, radius = selectedRadius + 2.dp.toPx(), center = pt)
                            drawCircle(color = trendColor, radius = selectedRadius, center = pt)
                        }
                    }
                }
        )
    }
}

private fun nearestPointIndex(x: Float, width: Float, pad: Float, count: Int): Int {
    if (count <= 1) return 0
    val usable = (width - pad * 2f).coerceAtLeast(1f)
    val ratio = ((x - pad) / usable).coerceIn(0f, 1f)
    return (ratio * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
