package com.example.mymenuapp.ui.components

import android.content.Context
import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.toPath
import androidx.graphics.shapes.transformed
import com.example.mymenuapp.ui.theme.SpatialFastSpring
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.readAnimatorDurationScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SetStatus { Planned, Active, Done }

private const val ShapeSegments = 72
private const val PlannedSizeRatio = 40f / 56f
private const val ActiveSizeRatio = 48f / 56f
private const val ShapeRadiusRatio = 0.4f
private const val ShapeStrokeRatio = 0.05f
private val ShapeStroke = Stroke(width = ShapeStrokeRatio / ShapeRadiusRatio)

internal const val ActiveFillAlpha = 0.12f
internal const val ActiveTickAlpha = 0.55f
internal const val DoneWaveAmplitude = 0.09f
internal const val DoneWaveFillAlpha = 0.16f

private val PlannedPolygon = RoundedPolygon.circle(numVertices = ShapeSegments, radius = 1f)

/** 9-lappet bølge for færdigt sæt; datostriben tegner samme form (DS-015). */
internal val DoneWavePolygon = petalPolygon(lobes = 9, amplitude = DoneWaveAmplitude, phase = 0f)

private fun SetStatus.sizeRatio(): Float =
    if (this == SetStatus.Active) ActiveSizeRatio else PlannedSizeRatio

private fun SetStatus.amplitude(): Float = when (this) {
    SetStatus.Planned -> 0f
    SetStatus.Active -> 0f
    SetStatus.Done -> DoneWaveAmplitude
}

// Klipper interaktionen til formen; radius dækker ringens streg og kronblade, så formen ikke beskæres.
internal fun SetStatus.clipShape(): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // En målt højde på 0 giver en degenereret matrix, og RoundedPolygon kaster så på tom cubic-liste.
        if (size.minDimension <= 0f) return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        val ratio = sizeRatio()
        val drawn = size.minDimension * ShapeRadiusRatio * ratio
        val strokeHalf = size.minDimension * ShapeStrokeRatio * ratio / 2f
        val radius = drawn * (1f + amplitude()) + strokeHalf * 2f
        val matrix = Matrix().apply {
            setScale(radius, radius)
            postTranslate(size.width / 2f, size.height / 2f)
        }
        return Outline.Generic(polygon().transformed(matrix).toPath().asComposePath())
    }
}

private fun SetStatus.polygon(): RoundedPolygon = when (this) {
    // UX-02 / #144.3: aktivt sæt er en cirkel med subtilt tint + dæmpet flueben (aldrig tomt squircle).
    SetStatus.Planned, SetStatus.Active -> PlannedPolygon
    SetStatus.Done -> DoneWavePolygon
}

private val DoneWaveMorph = Morph(PlannedPolygon, DoneWavePolygon)

/** Morphen cirkel → færdig-bølge, så sæt og dag deler både form og overgang (DS-015). */
internal fun doneWavePath(progress: Float) = DoneWaveMorph.toPath(progress)

private fun petalPolygon(lobes: Int, amplitude: Float, phase: Float): RoundedPolygon {
    val points = FloatArray(ShapeSegments * 2)
    for (i in 0 until ShapeSegments) {
        val angle = i.toFloat() / ShapeSegments * (2 * PI).toFloat()
        val radius = 1f + amplitude * cos(lobes * angle + phase)
        points[i * 2] = radius * cos(angle)
        points[i * 2 + 1] = radius * sin(angle)
    }
    return RoundedPolygon(points, CornerRounding.Unrounded)
}

/** Systemets "fjern animationer" sætter skalaen til 0; så skal morph springes over (#L55). */
internal fun statusAnimationEnabled(animatorDurationScale: Float): Boolean =
    animatorDurationScale > 0f

/** Læses ved hvert statusskift, så en ændring i systemindstillingen virker uden genstart. */
internal fun systemAnimationScale(context: Context): Float = readAnimatorDurationScale(context)

/** Et statusskift; `animate = false` betyder, at formen skifter i samme frame (#L55). */
internal data class StatusMorph(val from: SetStatus, val to: SetStatus, val animate: Boolean)

internal fun statusMorph(from: SetStatus, target: SetStatus, animationsEnabled: Boolean): StatusMorph? =
    if (from == target) null else StatusMorph(from = from, to = target, animate = animationsEnabled)

/** Lucide-fluebenens punkter og ramme; ikonet gav 20/24 × 2 = 1,67dp, mens tavlen kræver 3dp. */
internal const val SetStatusCheckViewport = 24f
internal val SetStatusCheckGlyphSize = 20.dp
internal val SetStatusCheckStrokeWidth = 3.dp
internal val SetStatusCheckPoints = listOf(Offset(20f, 6f), Offset(9f, 17f), Offset(4f, 12f))

internal fun setStatusCheckPath(sizePx: Float): Path {
    val scale = sizePx / SetStatusCheckViewport
    return Path().apply {
        moveTo(SetStatusCheckPoints.first().x * scale, SetStatusCheckPoints.first().y * scale)
        for (point in SetStatusCheckPoints.drop(1)) lineTo(point.x * scale, point.y * scale)
    }
}

/** Fluebenet tegnes kun ind ved skift TIL færdig og kun når bevægelse er slået til. */
internal fun shouldDrawTick(morph: StatusMorph, motionEnabled: Boolean): Boolean =
    morph.animate && motionEnabled && morph.to == SetStatus.Done

/** Stroke-trim af [full] fra 0 til [fraction]; 1 giver hele stien. */
internal fun trimmedCheckPath(full: Path, fraction: Float): Path {
    if (fraction >= 1f) return full
    val measure = PathMeasure().apply { setPath(full, false) }
    return Path().apply {
        measure.getSegment(0f, measure.length * fraction.coerceIn(0f, 1f), this, true)
    }
}

internal fun setStatusCheckStroke(density: Density): Stroke = Stroke(
    width = with(density) { SetStatusCheckStrokeWidth.toPx() },
    cap = StrokeCap.Round,
    join = StrokeJoin.Round
)

@Composable
fun SetStatusShape(status: SetStatus, modifier: Modifier = Modifier) {
    var from by remember { mutableStateOf(status) }
    var to by remember { mutableStateOf(status) }
    val progress = remember { Animatable(1f) }
    val tickProgress = remember { Animatable(1f) }
    val motionOn = motionEnabled()
    LaunchedEffect(status) {
        val morph = statusMorph(
            from = to,
            target = status,
            animationsEnabled = motionOn
        ) ?: return@LaunchedEffect
        from = morph.from
        if (shouldDrawTick(morph, motionOn)) {
            tickProgress.snapTo(0f)
            launch { tickProgress.animateTo(1f, SpatialFastSpring) }
        } else {
            tickProgress.snapTo(1f)
        }
        if (morph.animate) {
            progress.snapTo(0f)
            to = morph.to
            progress.animateTo(1f, SpatialFastSpring)
        } else {
            to = morph.to
            progress.snapTo(1f)
        }
    }

    val scheme = MaterialTheme.colorScheme
    fun ringColor(status: SetStatus): Color = when (status) {
        SetStatus.Planned -> scheme.outline
        SetStatus.Active -> scheme.primary
        // Ringen bærer færdig-tilstanden; den 16 %-flade måler under 3:1 alene (#R4:A11Y-009).
        SetStatus.Done -> scheme.tertiary
    }
    fun fillColor(status: SetStatus): Color = when (status) {
        SetStatus.Planned -> scheme.primary.copy(alpha = 0f)
        SetStatus.Active -> scheme.primary.copy(alpha = ActiveFillAlpha)
        SetStatus.Done -> scheme.tertiary.copy(alpha = DoneWaveFillAlpha)
    }
    fun tickColor(status: SetStatus): Color = when (status) {
        SetStatus.Planned -> scheme.primary.copy(alpha = 0f)
        SetStatus.Active -> scheme.primary.copy(alpha = ActiveTickAlpha)
        SetStatus.Done -> scheme.tertiary
    }

    val fromRing = ringColor(from)
    val toRing = ringColor(to)
    val fromFill = fillColor(from)
    val toFill = fillColor(to)
    val fromTick = tickColor(from)
    val toTick = tickColor(to)
    val fromRatio = from.sizeRatio()
    val toRatio = to.sizeRatio()

    val morph = remember(from, to) { Morph(from.polygon(), to.polygon()) }
    val androidPath = remember { android.graphics.Path() }
    val composePath = remember(androidPath) { androidPath.asComposePath() }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Spacer(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    onDrawBehind {
                        if (size.minDimension <= 0f) return@onDrawBehind
                        val p = progress.value
                        val ratio = lerpFloat(fromRatio, toRatio, p)
                        val radius = size.minDimension * ShapeRadiusRatio * ratio
                        if (radius <= 0f) return@onDrawBehind
                        androidPath.rewind()
                        morph.toPath(p, androidPath)
                        val fill = lerpColor(fromFill, toFill, p)
                        val ring = lerpColor(fromRing, toRing, p)
                        withTransform({
                            translate(center.x, center.y)
                            scale(radius, radius, Offset.Zero)
                        }) {
                            if (fill.alpha > 0f) drawPath(composePath, fill)
                            drawPath(composePath, ring, style = ShapeStroke)
                        }
                    }
                }
        )
        Spacer(
            Modifier
                .size(SetStatusCheckGlyphSize)
                .drawWithCache {
                    if (size.minDimension <= 0f) return@drawWithCache onDrawBehind {}
                    val fullCheckPath = setStatusCheckPath(size.minDimension)
                    val pathMeasure = PathMeasure().apply { setPath(fullCheckPath, false) }
                    val segmentPath = Path()
                    val checkStroke = setStatusCheckStroke(this)
                    onDrawBehind {
                        val tick = lerpColor(fromTick, toTick, progress.value)
                        if (tick.alpha <= 0f) return@onDrawBehind
                        val fraction = tickProgress.value.coerceIn(0f, 1f)
                        val pathToDraw = if (fraction >= 1f) {
                            fullCheckPath
                        } else {
                            segmentPath.rewind()
                            pathMeasure.getSegment(0f, pathMeasure.length * fraction, segmentPath, true)
                            segmentPath
                        }
                        drawPath(
                            path = pathToDraw,
                            color = tick,
                            style = checkStroke
                        )
                    }
                }
        )
    }
}
