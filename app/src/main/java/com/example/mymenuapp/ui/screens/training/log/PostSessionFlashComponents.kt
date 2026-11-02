package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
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
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.formatCount
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.formatWeightInput
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SHORT_SESSIONS_NOTE =
    "Short two sessions in a row, so the weight drops one step"

@Composable
internal fun NextSessionCard(targets: List<NextSessionTargetUi>) {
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
internal fun RecordsCard(
    summary: AnalyticsCalculator.SessionSummary,
    hero: String,
    delta: Double,
    isNonTestingPhase: Boolean,
    activePeriodization: ProgramPeriodization?
) {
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
                Text(
                    hero,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface
                )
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
}

@Composable
internal fun SessionMetricsRow(answers: SurveyAnswers, onClick: () -> Unit) {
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

internal fun nextWeightLabel(target: NextSessionTargetUi): String =
    "${formatWeight(target.weight)} kg × ${target.reps}"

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

internal fun verdictLabel(target: NextSessionTargetUi): String = when (target.verdict) {
    SessionVerdict.PROGRESS -> "Progress"
    SessionVerdict.HOLD -> "Hold"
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
internal fun KgDeltaChip(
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

internal fun storedSurveyAnswers(workout: PlannedWorkout?): SurveyAnswers = SurveyAnswers(
    sleep = workout?.sleepQuality,
    stress = workout?.lifeStress,
    rpe = workout?.sessionFatigueRating,
    bodyweight = workout?.bodyweightKg?.let(::formatWeightInput).orEmpty()
)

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

internal fun weekAdvancedMessage(payload: WeekAdvanceUndoPayload): String =
    "Now ${payload.newBlockType.displayName} week ${payload.newWeekInBlock}"

internal fun formatTonnage(v: Double): String = formatCount(v.roundToInt())

internal fun durationDeltaText(minutes: Long): String =
    "vs same workout ${if (minutes > 0) "+" else "−"}${abs(minutes)} min"
