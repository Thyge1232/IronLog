package com.example.mymenuapp.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.R

// Roboto Flex: ét variabelt snit; TextStyle har ingen wdth-akse, så hver bredde er sin egen family
// med kun wght 500/650/800 — en kalders FontWeight.Bold matcher 800 i stedet for falsk fed.
@OptIn(ExperimentalTextApi::class)
private fun robotoFlex(width: Int, grade: Int) = FontFamily(
    listOf(500, 650, 800).map { weight ->
        Font(
            R.font.roboto_flex,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.width(width.toFloat()),
                FontVariation.grade(grade)
            )
        )
    }
)

val WarningDark = Color(0xFFF5B83D)
val WarningLight = Color(0xFF8A5A00)
val OnWarningDark = Color(0xFF3D2A00)
val OnWarningLight = Color(0xFFFFFFFF)
val WarningContainerDark = Color(0xFF4A3800)
val WarningContainerLight = Color(0xFFFFE08A)
val OnWarningContainerDark = Color(0xFFFFE08A)
val OnWarningContainerLight = Color(0xFF2B1D00)

val warning: Color
    @Composable get() = if (isDark) WarningDark else WarningLight

val onWarning: Color
    @Composable get() = if (isDark) OnWarningDark else OnWarningLight

val warningContainer: Color
    @Composable get() = if (isDark) WarningContainerDark else WarningContainerLight

val onWarningContainer: Color
    @Composable get() = if (isDark) OnWarningContainerDark else OnWarningContainerLight

// Navigation og aktiv/valgt tilstand er dæmpet blå (docs/redesign/owner_decisions.md #37).
val NavigationBlueLight = Color(0xFF2F5A86)
val NavigationBlueDark = Color(0xFF9DBAD8)

val navigationBlue: Color
    @Composable get() = if (isDark) NavigationBlueDark else NavigationBlueLight

private val LightColorScheme = lightColorScheme(
    // Primær handling = fuld mætning (docs/redesign/owner_decisions.md #37).
    primary = Color(0xFF1560D0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0B3A80),
    inversePrimary = Color(0xFF8CC0FF),
    secondary = Color(0xFF4F5B6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3DEEE),
    onSecondaryContainer = Color(0xFF1A2433),
    tertiary = Color(0xFF0B7A53),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9F2E0),
    onTertiaryContainer = Color(0xFF0B5A3D),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF14171C),
    surface = Color(0xFFF4F6F9),
    onSurface = Color(0xFF14171C),
    surfaceVariant = Color(0xFFE8ECF2),
    onSurfaceVariant = Color(0xFF555D6B),
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFF2A2F36),
    inverseOnSurface = Color(0xFFEEF1F5),
    outline = Color(0xFF6F7787),
    outlineVariant = Color(0xFFD8DDE6),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFFD9DEE5),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FC),
    surfaceContainer = Color(0xFFEEF2F6),
    surfaceContainerHigh = Color(0xFFE5EAF0),
    surfaceContainerHighest = Color(0xFFDCE2EA),
)

private val DarkColorScheme = darkColorScheme(
    // Primær handling = fuld mætning (docs/redesign/owner_decisions.md #37).
    primary = Color(0xFF4C9AFF),
    onPrimary = Color(0xFF04203F),
    primaryContainer = Color(0xFF1A3F63),
    onPrimaryContainer = Color(0xFFBFDCFF),
    inversePrimary = Color(0xFF1560D0),
    secondary = Color(0xFFB7C3D6),
    onSecondary = Color(0xFF213041),
    secondaryContainer = Color(0xFF2E3542),
    onSecondaryContainer = Color(0xFFDCE4F0),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF032A1C),
    tertiaryContainer = Color(0xFF0F3B2C),
    onTertiaryContainer = Color(0xFF6EE7B7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121418),
    onBackground = Color(0xFFE6E8EC),
    surface = Color(0xFF121418),
    onSurface = Color(0xFFE6E8EC),
    surfaceVariant = Color(0xFF262B33),
    onSurfaceVariant = Color(0xFFA3AAB5),
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFFE6E8EC),
    inverseOnSurface = Color(0xFF2A2F36),
    outline = Color(0xFF808A99),
    outlineVariant = Color(0xFF3A404A),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFF121418),
    surfaceBright = Color(0xFF363C45),
    surfaceContainerLowest = Color(0xFF0D0F12),
    surfaceContainerLow = Color(0xFF171A1F),
    surfaceContainer = Color(0xFF1C2026),
    surfaceContainerHigh = Color(0xFF262B33),
    surfaceContainerHighest = Color(0xFF30363F),
)

private val TextFamilyLight = robotoFlex(100, 0)
private val TextFamilyDark = robotoFlex(100, -25)
private val HeadlineFamilyLight = robotoFlex(120, 0)
private val HeadlineFamilyDark = robotoFlex(120, -25)
private val HeadlineTightFamilyLight = robotoFlex(115, 0)
private val HeadlineTightFamilyDark = robotoFlex(115, -25)
private val ActiveCellFamilyLight = robotoFlex(118, 0)
private val ActiveCellFamilyDark = robotoFlex(118, -25)
private val TimerFamilyLight = robotoFlex(130, 0)
private val TimerFamilyDark = robotoFlex(130, -25)

private fun digitStyle(family: FontFamily, size: TextUnit, lineHeight: TextUnit) = TextStyle(
    fontFamily = family,
    fontWeight = FontWeight(800),
    fontSize = size,
    lineHeight = lineHeight,
    fontFeatureSettings = "tnum"
)

private val TimerValueLight = digitStyle(TimerFamilyLight, 36.sp, 40.sp)
private val TimerValueDark = digitStyle(TimerFamilyDark, 36.sp, 40.sp)
private val ActiveCellValueLight = digitStyle(ActiveCellFamilyLight, 24.sp, 28.sp)
private val ActiveCellValueDark = digitStyle(ActiveCellFamilyDark, 24.sp, 28.sp)

val IronLogTimerValue: TextStyle
    @Composable get() = if (isDark) TimerValueDark else TimerValueLight

val IronLogActiveCellValue: TextStyle
    @Composable get() = if (isDark) ActiveCellValueDark else ActiveCellValueLight

val IronLogNumpadDigit: TextStyle
    @Composable get() = if (isDark) ActiveCellValueDark else ActiveCellValueLight

val IronLogHeroValue: TextStyle
    @Composable get() = if (isDark) ActiveCellValueDark else ActiveCellValueLight

private fun ironLogTypography(grade: Int): Typography {
    val text = if (grade < 0) TextFamilyDark else TextFamilyLight
    val label = text
    val headline = if (grade < 0) HeadlineFamilyDark else HeadlineFamilyLight
    val headlineTight = if (grade < 0) HeadlineTightFamilyDark else HeadlineTightFamilyLight
    val timer = if (grade < 0) TimerFamilyDark else TimerFamilyLight
    val titleMediumStyle = TextStyle(
        fontFamily = label,
        fontWeight = FontWeight(650),
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    )
    val bodyLargeStyle = TextStyle(
        fontFamily = text,
        fontWeight = FontWeight(500),
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    )
    val bodyMediumStyle = TextStyle(
        fontFamily = text,
        fontWeight = FontWeight(500),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    )
    val bodySmallStyle = TextStyle(
        fontFamily = text,
        fontWeight = FontWeight(500),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
    val labelLargeStyle = TextStyle(
        fontFamily = label,
        fontWeight = FontWeight(650),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    )
    val labelMediumStyle = TextStyle(
        fontFamily = label,
        fontWeight = FontWeight(650),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
    return Typography(
        displayLarge = TextStyle(
            fontFamily = timer,
            fontWeight = FontWeight(800),
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontFeatureSettings = "tnum"
        ),
        displayMedium = TextStyle(
            fontFamily = headline,
            fontWeight = FontWeight(650),
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontFeatureSettings = "tnum"
        ),
        displaySmall = TextStyle(
            fontFamily = headlineTight,
            fontWeight = FontWeight(650),
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = headlineTight,
            fontWeight = FontWeight(650),
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = label,
            fontWeight = FontWeight(650),
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontFeatureSettings = "tnum"
        ),
        headlineSmall = TextStyle(
            fontFamily = label,
            fontWeight = FontWeight(650),
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontFeatureSettings = "tnum"
        ),
        titleLarge = TextStyle(
            fontFamily = text,
            fontWeight = FontWeight(500),
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontFeatureSettings = "tnum"
        ),
        titleMedium = titleMediumStyle,
        titleSmall = labelLargeStyle,
        bodyLarge = bodyLargeStyle,
        bodyMedium = bodyMediumStyle,
        bodySmall = bodySmallStyle,
        labelLarge = labelLargeStyle,
        labelMedium = labelMediumStyle,
        labelSmall = labelMediumStyle.copy(letterSpacing = 0.04.em)
    )
}

val IronLogCellValue: TextStyle
    @Composable get() = MaterialTheme.typography.titleLarge

val IronLogDataLabel: TextStyle
    @Composable get() = MaterialTheme.typography.labelMedium

val IronLogSheetSubtitle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyMedium

// TextAutoSize-gulve: skaleringsuafhængige gulve via ironLogScaleIndependentFloor (R7:DS-004 / R8:A11Y-001).
val IronLogAutoSizeFloorTitle: TextUnit
    @Composable get() = ironLogScaleIndependentFloor(floorDp = 12f, max = 24.sp)
val IronLogAutoSizeFloorMeta: TextUnit
    @Composable get() = ironLogScaleIndependentFloor(floorDp = 12f, max = 22.sp)
val IronLogAutoSizeFloorCaption: TextUnit
    @Composable get() = ironLogScaleIndependentFloor(floorDp = 10f, max = 20.sp)
val IronLogAutoSizeFloorValue: TextUnit
    @Composable get() = ironLogScaleIndependentFloor(floorDp = 14f, max = 28.sp)

/** Autosize-gulv på [floorDp] uanset fontScale (et sp-gulv vokser og stopper aldrig krympningen); loft [max]. */
@Composable
fun ironLogScaleIndependentFloor(floorDp: Float, max: TextUnit): TextUnit {
    val floor = (floorDp / LocalDensity.current.fontScale).sp
    return if (floor.value > max.value) max else floor
}

// Fem radietrin (DS-003): input 8, handling 12, gruppe 16, overlay 28, pill 999.
val ChipCornerRadius = 8.dp
val CardCornerRadius = 16.dp
val InputShape = RoundedCornerShape(ChipCornerRadius)
val ActionShape = RoundedCornerShape(12.dp)
val GroupShape = RoundedCornerShape(CardCornerRadius)
val IronLogTextFieldShape = InputShape

private val IronLogShapes = androidx.compose.material3.Shapes(
    extraSmall = InputShape,
    small = InputShape,
    medium = ActionShape,
    large = GroupShape
)

private val OverlayRadius = 28.dp
val SheetShape = RoundedCornerShape(topStart = OverlayRadius, topEnd = OverlayRadius)
val DialogShape = RoundedCornerShape(OverlayRadius)
val PillShape = RoundedCornerShape(999.dp)
val SheetSectionShape = GroupShape
val SetCellShape = InputShape
val TimerBarShape = RoundedCornerShape(OverlayRadius)
val SheetGutter = 20.dp

// Kortflise og vælger-række arver gruppe- og handlingstrinnet; 20 og 6 udgår (DS-003).
val CardShape = GroupShape
val PickerRowShape = ActionShape

fun groupedVerticalCardShape(
    index: Int,
    count: Int,
    outer: Dp = CardCornerRadius,
    inner: Dp = ChipCornerRadius
): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outer)
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

fun groupedHorizontalItemShape(
    index: Int,
    count: Int,
    outer: Dp = CardCornerRadius,
    inner: Dp = ChipCornerRadius
): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outer)
    val start = if (index == 0) outer else inner
    val end = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

val CardContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest

val SheetContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest

val SheetSectionContainer: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh

val DialogContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest

/** Scrim: 0,40 lyst / 0,60 mørkt. */
val SheetScrim: Color
    @Composable get() = MaterialTheme.colorScheme.scrim.copy(alpha = if (isDark) 0.60f else 0.40f)

val PrimaryActionHeight = 56.dp

/** Gulvet for fanelabels i nav-baren, så autoSize kan krympe ved stor skrift. */
val NavLabelMinFontSize: TextUnit
    @Composable get() = ironLogScaleIndependentFloor(floorDp = 8f, max = 16.sp)
val SecondaryActionHeight = 48.dp
val SetRowHeight = 56.dp
val CollapsedExerciseCardHeight = 64.dp
val ChipMinHeight = 40.dp

const val HighlightAlpha = 0.15f

/** State-layer overlay til tryktilstande på overflader (0.16f sikrer ≥4.5:1 kontrast for onSurface-ikoner). */
const val PressedStateAlpha = 0.16f

/** Alfa til foreslåede placeholder-værdier (sikrer ≥4.5:1 kontrast). */
const val PlaceholderAlpha = 0.65f


val ScreenPadding = 16.dp
// DESIGN.md spacing.lg: luft over og under en tom-tilstand.
val SpacingLarge = 24.dp
val SheetPadding = 20.dp
val EmptyStatePadding = 32.dp
val BottomBarPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
val AccentBarWidth = 4.dp


val CardHairline: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

val ControlBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val MenuBorder: BorderStroke
    @Composable get() = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

val ControlBorderStroke: BorderStroke
    @Composable get() = BorderStroke(1.dp, ControlBorder)

// Semantiske kontrolroller; paletten er uændret (docs/redesign/owner_decisions.md #70).
val ControlOutline: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val SelectedOutline: Color
    @Composable get() = MaterialTheme.colorScheme.primary

val CardBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

// #76: #C62828 lyst / #EF5350 mørkt; tekst #FFFFFF / #1C2026 (4,08:1 mod surfaceContainerHigh, 4,69:1).
val DestructiveFill: Color
    @Composable get() = if (isDark) Color(0xFFEF5350) else Color(0xFFC62828)
val OnDestructiveFill: Color
    @Composable get() = if (isDark) Color(0xFF1C2026) else Color.White

val WarningIndicator: Color
    @Composable get() = warning


/** Lyst tema: subtil 1dp kant på hvide kort mod kølig grå baggrund; mørkt: ingen kant. Standard for IndustrialSectionCard. */
val CardDefaultBorder: BorderStroke?
    @Composable get() = if (isDark) null else BorderStroke(1.dp, CardHairline)

/** Kortskygge: 0dp i begge temaer (UX-01 / #144.1 — tonal overflade + subtil 1dp kant i lyst tema). */
val CardShadowElevation: Dp
    @Composable get() = 0.dp

private val SnackbarActionDark = Color(0xFF8CC0FF)

/** Snackbar-flade (UX-10 / #144.2): hævet mørk flade i mørkt tema, mørk kontrastflade i lyst. */
val SnackbarContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.inverseSurface

val SnackbarContent: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.inverseOnSurface

/** Undo/action-farve: 6,43:1 mod surfaceContainerHighest (mørkt) og 7,12:1 mod inverseSurface (lyst). */
val SnackbarAction: Color
    @Composable get() = if (isDark) SnackbarActionDark else MaterialTheme.colorScheme.inversePrimary

val SnackbarBorder: BorderStroke?
    @Composable get() = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null

/** Segmented control-flader (UX-16 / #144.2): forsænket track med flydende aktiv pille i høj kontrast. */
val SegmentedTrackContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh

val SegmentedActivePill: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceBright


val TextBlue: Color
    @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer


/** Subtil 1dp overkant på sticky bund-bars i begge temaer. */
@Composable
fun Modifier.footerTopEdge(): Modifier {
    val color = MaterialTheme.colorScheme.outline
    val edgeModifier = remember(color) {
        Modifier.drawWithCache {
            val stroke = 1.dp.toPx()
            val y = stroke / 2f
            val start = Offset(0f, y)
            val end = Offset(size.width, y)
            onDrawWithContent {
                drawContent()
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = stroke
                )
            }
        }
    }
    return this.then(edgeModifier)
}


val IronLogCompactShape = InputShape

val SignalGreenOnTint: Color
    @Composable get() = MaterialTheme.colorScheme.onTertiaryContainer
val SignalAmberOnTint: Color
    @Composable get() = onWarningContainer
val SignalRedOnTint: Color
    @Composable get() = MaterialTheme.colorScheme.onErrorContainer


// ═════════════════════════════════════════════════════════════════
// SEMANTIC ROLES
// ═════════════════════════════════════════════════════════════════

enum class SignalRole { SUCCESS, WARNING, DANGER, NEUTRAL }

@Immutable
data class SignalPalette(
    val base: Color,
    val tint: Color,
    val onTint: Color,
    val border: Color?
)

private const val SIGNAL_TINT_ALPHA = 0.12f

@Composable
fun signalPalette(role: SignalRole): SignalPalette = when (role) {
    SignalRole.SUCCESS -> MaterialTheme.colorScheme.tertiary.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalGreenOnTint, null)
    }
    SignalRole.WARNING -> warning.let {
        SignalPalette(
            base = it,
            tint = if (isDark) it.copy(alpha = SIGNAL_TINT_ALPHA) else WarningContainerLight,
            onTint = SignalAmberOnTint,
            border = null
        )
    }
    SignalRole.DANGER -> MaterialTheme.colorScheme.error.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalRedOnTint, null)
    }
    SignalRole.NEUTRAL -> SignalPalette(
        base = MaterialTheme.colorScheme.onSurfaceVariant,
        tint = MaterialTheme.colorScheme.surfaceVariant,
        onTint = MaterialTheme.colorScheme.onSurfaceVariant,
        border = null
    )
}

// ═════════════════════════════════════════════════════════════════
// MAIN THEME
// ═════════════════════════════════════════════════════════════════

internal val LocalIsDarkTheme = compositionLocalOf<Boolean?> { null }

private val isDark: Boolean
    @Composable get() = LocalIsDarkTheme.current ?: isSystemInDarkTheme()

internal fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val next = current.baseContext
        if (next === current) return null
        current = next
    }
    return current as? Activity
}

@Composable
fun IronLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = remember(darkTheme) { ironLogTypography(if (darkTheme) -25 else 0) }
    val motionEnabled = LocalMotionEnabled.current ?: rememberMotionEnabled()

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalMotionEnabled provides motionEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = IronLogShapes,
            content = content
        )
    }
}