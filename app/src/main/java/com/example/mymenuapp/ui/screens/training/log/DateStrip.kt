package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.alpha
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.toPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.CelebrationSpring
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

// 8dp gutter: syv celler i (360−16)/7 = 49,1dp holder DESIGN.md's 48dp-krav (R4:A11Y-004).
private val DateStripGutter = 8.dp
private const val STRIP_TOTAL_DAYS = 7000
private const val STRIP_CENTER_INDEX = STRIP_TOTAL_DAYS / 2

@Composable
fun DateStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    dayLabels: Map<LocalDate, DayLabel>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onSelectedDateTapped: (() -> Unit)? = null,
    /** Forløbne dage med loggede sæt men uden afsluttet pas; tegnes som "partial" i stedet for X. */
    partialDates: Set<LocalDate> = emptySet(),
) {
    val anchorMonday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val selectedMondayIndex = remember(anchorMonday, selectedDate) {
        val selectedMonday = selectedDate.with(DayOfWeek.MONDAY)
        (STRIP_CENTER_INDEX + ChronoUnit.DAYS.between(anchorMonday, selectedMonday).toInt())
            .coerceIn(0, STRIP_TOTAL_DAYS - 7)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedMondayIndex)
    LaunchedEffect(selectedMondayIndex) {
        if (listState.firstVisibleItemIndex != selectedMondayIndex ||
            listState.firstVisibleItemScrollOffset != 0
        ) {
            listState.animateScrollToItem(selectedMondayIndex)
        }
    }
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val motion = motionEnabled()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = DateStripGutter, end = DateStripGutter, bottom = 8.dp)
    ) {
        val cellWidth = maxWidth / 7
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                count = STRIP_TOTAL_DAYS,
                key = { index -> index }
            ) { index ->
                val date = anchorMonday.plusDays((index - STRIP_CENTER_INDEX).toLong())
                val isSelected = date == selectedDate
                val isToday = date == today
                val dayLabel = dayLabels[date]
                // Første værdi pr. dato: allerede færdige dage tegnes direkte i sluttilstand.
                val firstSeenCompleted = remember(date) { dayLabel?.isCompleted == true }
                val isPartial = date.isBefore(today) && dayLabel != null && !dayLabel.isCompleted &&
                    (dayLabel.hasLoggedSets || date in partialDates)
                val isMissed = date.isBefore(today) && dayLabel != null && !dayLabel.isCompleted &&
                    !isPartial
                val dayStates = buildList {
                    if (isSelected) add("selected")
                    if (dayLabel?.isCompleted == true) add("workout completed")
                    if (isPartial) add("partial")
                    if (isMissed) add("missed")
                }
                val weekday = date.format(DATE_STRIP_DAY_FORMATTER)
                val contentLabel = if (isToday) "$weekday ${date.dayOfMonth}, today"
                else "$weekday ${date.dayOfMonth}"

                Surface(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        if (date == selectedDate && onSelectedDateTapped != null) {
                            onSelectedDateTapped()
                        } else {
                            onDateSelected(date)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .width(cellWidth)
                        .semantics {
                            contentDescription = contentLabel
                            if (dayStates.isNotEmpty()) stateDescription = dayStates.joinToString(", ")
                            selected = isSelected
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 74.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top)
                    ) {
                        // Valgt = flade + 1dp SelectedOutline; ✓ kun for gennemførte pas (#64, #76).
                        // labelMedium er 650 i temaet (DESIGN.md:233), så "Today" bæres af farven
                        // alene. Gulv 10 dp uanset skala, så "Today" krymper i stedet for at klippe.
                        val labelMax = MaterialTheme.typography.labelMedium.fontSize
                        Text(
                            text = if (isToday) "Today" else weekday,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isToday) scheme.primary else scheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            // Fast linjehøjde i alle kolonner: et krympet "Today" må ikke flytte datotallet.
                            modifier = Modifier.height(
                                with(LocalDensity.current) { MaterialTheme.typography.labelMedium.lineHeight.toDp() }
                            ),
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = ironLogScaleIndependentFloor(10f, labelMax),
                                maxFontSize = labelMax
                            )
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                                .background(
                                    if (isSelected) scheme.secondaryContainer else Color.Transparent,
                                    CircleShape
                                )
                                .then(
                                    if (isSelected) Modifier.border(1.dp, SelectedOutline, CircleShape)
                                    else Modifier
                                )
                        ) {
                            val dayMax = MaterialTheme.typography.titleMedium.fontSize
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight(650),
                                color = if (isSelected) scheme.onSecondaryContainer else scheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                autoSize = TextAutoSize.StepBased(
                                    minFontSize = ironLogScaleIndependentFloor(11f, dayMax),
                                    maxFontSize = dayMax
                                )
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(14.dp)
                        ) {
                            when {
                                dayLabel == null -> Unit
                                dayLabel.isCompleted -> CompletedDayMarker(
                                    animate = shouldMorphCompletion(
                                        firstSeenCompleted = firstSeenCompleted,
                                        nowCompleted = true,
                                        motionEnabled = motion
                                    )
                                )
                                isPartial -> Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(10.dp)
                                        .border(2.dp, scheme.tertiary, CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .background(scheme.tertiary, CircleShape)
                                    )
                                }
                                isMissed -> Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .border(2.dp, scheme.outline, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Morph kører kun når dagen blev færdig mens striben var synlig (ikke ved første visning). */
internal fun shouldMorphCompletion(
    firstSeenCompleted: Boolean,
    nowCompleted: Boolean,
    motionEnabled: Boolean
): Boolean = motionEnabled && nowCompleted && !firstSeenCompleted

private const val CookieSegments = 72
private const val CookieLobes = 9
private const val CookieAmplitude = 0.06f
private const val CheckFadeStart = 0.6f

private val CircleStartPolygon = RoundedPolygon.circle(numVertices = CookieSegments, radius = 1f)
private val CookiePolygon: RoundedPolygon = run {
    val points = FloatArray(CookieSegments * 2)
    for (i in 0 until CookieSegments) {
        val angle = i.toFloat() / CookieSegments * (2 * PI).toFloat()
        val radius = 1f + CookieAmplitude * cos(CookieLobes * angle)
        points[i * 2] = radius * cos(angle)
        points[i * 2 + 1] = radius * sin(angle)
    }
    RoundedPolygon(points, CornerRounding.Unrounded)
}
private val CookieMorph = Morph(CircleStartPolygon, CookiePolygon)

/** Færdigt pas = cookie (DESIGN.md regel 13): primaryContainer-fyld med flueben, morpher fra cirkel. */
@Composable
private fun CompletedDayMarker(animate: Boolean) {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) progress.animateTo(1f, CelebrationSpring) else progress.snapTo(1f)
    }
    val scheme = MaterialTheme.colorScheme
    val fill = scheme.primaryContainer
    // CelebrationSpring overskyder 1; morph og alpha må kun se 0..1.
    val p = progress.value.coerceIn(0f, 1f)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(14.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val path = CookieMorph.toPath(p).asComposePath()
            val radius = size.minDimension / 2f / (1f + CookieAmplitude)
            withTransform({
                translate(center.x, center.y)
                scale(radius, radius, Offset.Zero)
            }) { drawPath(path, fill) }
        }
        Icon(
            imageVector = Lucide.Check,
            contentDescription = null,
            tint = scheme.onPrimaryContainer,
            modifier = Modifier
                .size(10.dp)
                .alpha(((p - CheckFadeStart) / (1f - CheckFadeStart)).coerceIn(0f, 1f))
        )
    }
}
