package com.example.mymenuapp.ui.screens.analytics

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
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
                EmptySectionText("No sets logged in period")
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
            value = hardSets?.let { Math.round(animatedCountUp(it.toFloat())).toString() } ?: "—",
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
                val maxValueSize = MaterialTheme.typography.displayMedium.fontSize
                val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
                Text(
                    text = value,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = minValueSize, maxFontSize = maxValueSize),
                    modifier = if (valueDescription != null) Modifier.semantics { contentDescription = valueDescription } else Modifier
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

/** The chip's calendar span in words, so a caption never names 26 or 52 weeks for 6M/1Y (K4-01). */
internal fun chartPeriodSpanLabel(period: ChartPeriod): String = when (period) {
    ChartPeriod.LAST_4_WEEKS -> "4 weeks"
    ChartPeriod.LAST_12_WEEKS -> "12 weeks"
    ChartPeriod.LAST_6_MONTHS -> "6 months"
    ChartPeriod.LAST_YEAR -> "1 year"
}

/** The button names the chip the lifter picked, so "6M" never reads as "26 weeks". */
internal fun coachCtaLabel(period: ChartPeriod): String = when (period) {
    ChartPeriod.LAST_4_WEEKS -> "Ask the coach about the last 4 weeks"
    ChartPeriod.LAST_12_WEEKS -> "Ask the coach about the last 12 weeks"
    ChartPeriod.LAST_6_MONTHS -> "Ask the coach about the last 6 months"
    ChartPeriod.LAST_YEAR -> "Ask the coach about the last year"
}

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
    IronLogPrimaryButton(
        onClick = {
            val (fromDate, toDate) = chartPeriodRange(period, today)
            onNavigateToAiExport(fromDate, toDate, exerciseIds)
        },
        modifier = modifier.fillMaxWidth(),
        height = SecondaryActionHeight,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(
            text = coachCtaLabel(period),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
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

/** Progression may be green; a regression is neutral, never a danger signal (DESIGN.md:206). */
internal fun deltaSignalRole(delta: Float): SignalRole =
    if (delta > 0f) SignalRole.SUCCESS else SignalRole.NEUTRAL

/** Delta i kg: "±0\u00A0kg" ved nul som på tavlen, ellers fortegn med ægte minus (B10-P2-6). */
internal fun formatDeltaKg(delta: Float): String =
    if (formatComputedKg(kotlin.math.abs(delta).toDouble()) == "0.0") "±0\u00A0kg"
    else formatSignedKg(delta.toDouble()).replace(" kg", "\u00A0kg")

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
