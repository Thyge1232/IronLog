package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.motionEnabled
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun PersonalRecordsCard(prs: List<PrRow>, span: String, onOpenDetail: (Long, String) -> Unit) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // recentPrs har alle øvelser; PR-mærket kun hvor sættet også er all-time rekord (#112).
            SectionHeader(title = "Best this period", caption = "best set · last $span")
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
            .clickable(role = Role.Button, onClickLabel = "Open ${pr.exerciseName} details", onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Fast 28 dp-plads, så navnene flugter med og uden PR-mærke.
        // design-rules:allow GRID-4dp — samme bredde som RecordBadge (28 dp)
        if (pr.isRecord) RecordBadge() else Spacer(Modifier.size(28.dp))
        Text(
            text = pr.exerciseName,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${formatWeight(pr.weight)}\u00A0kg × ${pr.reps}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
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
            autoSize = TextAutoSize.StepBased(minFontSize = minDateSize, maxFontSize = maxDateSize),
            modifier = Modifier.widthIn(min = 64.dp)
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

@Composable
internal fun WholeBodyStats(
    frequency: TrainingFrequency?,
    relativeStrength: RelativeStrengthTrend,
    hardSets: Int?,
    span: String,
    onOpenBodyweightSheet: () -> Unit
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
    val bodyweightTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Bodyweight",
            value = relativeStrength.latestWeighInKg?.let { formatComputedKg(it.toDouble()) } ?: "—",
            sub = if (weighIns.isEmpty()) "Tap to log" else bodyweightSub(weighIns, span),
            modifier = m,
            onClick = onOpenBodyweightSheet
        )
    }

    if (LocalDensity.current.fontScale >= KPI_STACK_FONT_SCALE) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sessionsTile(Modifier.fillMaxWidth())
            hardSetsTile(Modifier.fillMaxWidth())
            bodyweightTile(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            sessionsTile(Modifier.weight(1f).fillMaxHeight())
            hardSetsTile(Modifier.weight(1f).fillMaxHeight())
            bodyweightTile(Modifier.weight(1f).fillMaxHeight())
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
    valueDescription: String? = null,
    animatedIntTarget: Int? = null,
    onClick: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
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
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                autoSize = TextAutoSize.StepBased(minFontSize = floorSize, maxFontSize = maxLabelSize)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                KpiValueText(
                    value = value,
                    animatedIntTarget = animatedIntTarget,
                    valueDescription = valueDescription
                )
                if (onClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Lucide.Plus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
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
    valueDescription: String? = null
) {
    val displayed = if (animatedIntTarget != null) {
        Math.round(animatedCountUp(animatedIntTarget.toFloat())).toString()
    } else {
        value
    }
    val maxValueSize = MaterialTheme.typography.displayMedium.fontSize
    val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
    Text(
        text = displayed,
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = minValueSize, maxFontSize = maxValueSize),
        modifier = if (valueDescription != null) Modifier.semantics { contentDescription = valueDescription } else Modifier
    )
}

/** The chip's calendar span in words, so a caption never names 26 or 52 weeks for 6M/1Y (K4-01). */
internal fun chartPeriodSpanLabel(period: ChartPeriod): String = when (period) {
    ChartPeriod.LAST_4_WEEKS -> "4 weeks"
    ChartPeriod.LAST_12_WEEKS -> "12 weeks"
    ChartPeriod.LAST_6_MONTHS -> "6 months"
    ChartPeriod.LAST_YEAR -> "1 year"
}

/** The button names the chip the lifter picked, so "6M" never reads as "26 weeks". */
internal fun coachCtaLabel(period: ChartPeriod): String =
    "Ask the coach · ${chartPeriodSpanLabel(period)}"

/** The chip's calendar span; 6M and 1Y are months, not 26/52 weeks (R5:LOGIC-017). */
internal fun chartPeriodRange(period: ChartPeriod, today: LocalDate): Pair<LocalDate, LocalDate> {
    val from = when (period) {
        ChartPeriod.LAST_6_MONTHS -> today.minusMonths(6)
        ChartPeriod.LAST_YEAR -> today.minusYears(1)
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
    modifier: Modifier = Modifier
) {
    IronLogSecondaryButton(
        text = coachCtaLabel(period),
        onClick = {
            val (fromDate, toDate) = chartPeriodRange(period, today)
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

internal fun bodyweightSub(weighIns: List<Float>, span: String): String =
    if (weighIns.size >= 2) "${formatDeltaKg(weighIns.last() - weighIns.first())} · $span" else "\u00A0kg"

/** Hvad den relative kolonne kan vise: kun et sæt uden vejning må bede om en vejning (LOGIC-021). */
internal enum class RelativeRowState { LOADED, MISSING_BODYWEIGHT, NO_SETS }

internal fun relativeRowState(row: KeyLiftRow): RelativeRowState = when {
    row.relativeTrend.series.isNotEmpty() -> RelativeRowState.LOADED
    row.trend.series.isNotEmpty() -> RelativeRowState.MISSING_BODYWEIGHT
    else -> RelativeRowState.NO_SETS
}

/** Progression may be green; a regression or a plateau is neutral, never a danger signal (DESIGN.md:206). */
internal fun deltaSignalRole(delta: Float, isFlat: Boolean = false): SignalRole =
    if (!isFlat && delta > 0f) SignalRole.SUCCESS else SignalRole.NEUTRAL

/** Delta i kg: "±0\u00A0kg" ved nul som på tavlen, ellers fortegn med ægte minus (B10-P2-6). */
internal fun formatDeltaKg(delta: Float): String =
    if (formatComputedKg(kotlin.math.abs(delta).toDouble()) == "0.0") "±0\u00A0kg"
    else formatSignedKg(delta.toDouble()).replace(" kg", "\u00A0kg")

/** e1RM-delta i hele kg som værdien selv; en brøkdel ville love en præcision tallet ikke har (UI-012). */
internal fun formatDeltaE1rmKg(delta: Float): String {
    val rounded = Math.round(delta)
    val magnitude = Math.abs(rounded)
    return when {
        magnitude == 0 -> "±0\u00A0kg"
        rounded > 0 -> "+$magnitude\u00A0kg"
        else -> "\u2212$magnitude\u00A0kg"
    }
}

/** A move inside the noise band is a plateau; printing its number would overstate it (LOGIC-019). */
internal fun formatTrendDeltaKg(delta: Float, isFlat: Boolean): String =
    if (isFlat && Math.round(delta) != 0) "~ flat" else formatDeltaE1rmKg(delta)

/** Same rule for the xBW column; a true zero keeps the table's own "±0" writing. */
internal fun formatTrendDeltaXbw(delta: Float, isFlat: Boolean): String =
    if (isFlat && kotlin.math.abs(delta) >= 0.005f) "~ flat"
    else String.format(Locale.US, "%+.2f\u00D7BW", delta)

internal fun formatE1rm(value: Float): String = String.format(Locale.US, "%.0f", value)

/** Egen skala pr. løft (#68): 0 = seriens min, 1 = seriens max; en flad serie ligger på midterlinjen. */
internal fun sparklineFractions(series: List<Float>): List<Float> {
    val minValue = series.minOrNull() ?: return emptyList()
    val maxValue = series.maxOrNull() ?: return emptyList()
    val span = (maxValue - minValue).takeIf { it > 0f } ?: return series.map { 0.5f }
    return series.map { (it - minValue) / span }
}

internal val PROGRESS_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/** Aktie-stil trend-afgørelse (#108): sand hvis serien har ≥ 2 punkter og slutter ≥ starten.
 *  Styrer slutpunktet; linje og fyld farves pr. side af startlinjen (#110). */
internal fun sparklineIsGain(series: List<Float>): Boolean =
    series.size >= 2 && series.last() >= series.first()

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
    val isGain = sparklineIsGain(series)
    val gainColor = MaterialTheme.colorScheme.tertiary
    val lossColor = MaterialTheme.colorScheme.onSurfaceVariant
    val trendColor = if (isGain) gainColor else lossColor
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
                            colors = listOf(lossColor.copy(alpha = 0f), lossColor.copy(alpha = 0.32f)),
                            startY = baselineY,
                            endY = bottomY
                        )
                    } else null
                    val gainBrush = if (baselineY > pad) {
                        Brush.verticalGradient(
                            colors = listOf(gainColor.copy(alpha = 0.32f), gainColor.copy(alpha = 0f)),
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
                        // Farve pr. side af startlinjen: under = onSurfaceVariant, over = tertiary.
                        // Øvre klipning når en halv stregbredde under startlinjen, så flad serie er tertiary.
                        clipRect(right = pad + usableWidth * p) {
                            clipRect(top = baselineY, bottom = size.height) {
                                if (lossBrush != null) {
                                    drawPath(path = fillPath, brush = lossBrush)
                                }
                                drawPath(path = linePath, color = lossColor, style = stroke)
                            }
                            clipRect(top = 0f, bottom = baselineY + stroke.width / 2f) {
                                if (gainBrush != null) {
                                    drawPath(path = fillPath, brush = gainBrush)
                                }
                                drawPath(path = linePath, color = gainColor, style = stroke)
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
