package com.example.mymenuapp.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.R



val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val DataFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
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

val activeCell: Color
    @Composable get() = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.10f)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1560D0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0B3A80),
    inversePrimary = Color(0xFF4C9AFF),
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
    background = Color(0xFFF9FAFB),
    onBackground = Color(0xFF14171C),
    surface = Color(0xFFF9FAFB),
    onSurface = Color(0xFF14171C),
    surfaceVariant = Color(0xFFE6E9EE),
    onSurfaceVariant = Color(0xFF555D6B),
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFF2A2F36),
    inverseOnSurface = Color(0xFFEEF1F5),
    outline = Color(0xFF6F7787),
    outlineVariant = Color(0xFFC3C8D0),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFFD9DEE5),
    surfaceBright = Color(0xFFF9FAFB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F5F8),
    surfaceContainer = Color(0xFFE6E9EE),
    surfaceContainerHigh = Color(0xFFDEE3EA),
    surfaceContainerHighest = Color(0xFFD5DBE3),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4C9AFF),
    onPrimary = Color(0xFF04203F),
    primaryContainer = Color(0xFF0E2A4A),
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
    surfaceVariant = Color(0xFF1C2026),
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

private val IronLogTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    // bodySmall: 12sp Inter til korte beskrivelser og metadata.
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    )
)

val IronLogDataLabel = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum"
)

val IronLogDataBadge = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum"
)

val IronLogLabelMicro = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 8.sp,
    lineHeight = 10.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum"
)

/** 13sp undertitel i sheet-header; mellem bodySmall og bodyMedium. */
val IronLogSheetSubtitle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp
)

// 12sp DataFontFamily til graf-akser mod genskin.
val IronLogAxisLabel = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum"
)

/** 18sp DataFontFamily til sæt-cellens værdier (kg, reps, RPE). */
val IronLogCellValue = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    fontFeatureSettings = "tnum"
)

// 24sp DataFontFamily hero-værdi til primære fokustal / KPI.
val IronLogHeroValue = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 26.sp,
    fontFeatureSettings = "tnum"
)


private val IronLogShapes = androidx.compose.material3.Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(28.dp)
)

val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val DialogShape = RoundedCornerShape(28.dp)
val PillShape = RoundedCornerShape(999.dp)
val SheetSectionShape = RoundedCornerShape(16.dp)
val SetCellShape = RoundedCornerShape(12.dp)
val SheetGutter = 20.dp

val SheetContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest

val SheetSectionContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer

val DialogContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest

/** Scrim: 0,40 lyst / 0,60 mørkt. */
val SheetScrim: Color
    @Composable get() = MaterialTheme.colorScheme.scrim.copy(alpha = if (isDark) 0.60f else 0.40f)

val PrimaryActionHeight = 56.dp
val SecondaryActionHeight = 48.dp
val CellHeight = 44.dp
val SetRowHeight = 56.dp
val CollapsedExerciseCardHeight = 64.dp
val ChipMinHeight = 38.dp

const val HighlightAlpha = 0.15f

/** State-layer overlay til tryktilstande på overflader. */
const val PressedStateAlpha = 0.50f

/** Alfa til foreslåede placeholder-værdier (sikrer ≥4.5:1 kontrast). */
const val PlaceholderAlpha = 0.65f

/** Alfa til hviledags-dash i datostrippen (sikrer ≥4.5:1 kontrast). */
val RestDayMarkerAlpha: Float
    @Composable get() = if (isDark) 0.85f else 0.77f


val ScreenPadding = 16.dp
val SheetPadding = 20.dp
val DialogPadding = 24.dp
val EmptyStatePadding = 32.dp
val BottomBarPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
val SheetFooterPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 16.dp)
val AccentBarWidth = 4.dp
val RowPaddingCompact = 8.dp


val CardHairline: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

val DividerHairline: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

val ControlBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val MenuBorder: BorderStroke
    @Composable get() = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)


/** Kortskygge: kun lyst tema. Se DESIGN.md Elevation. */
val CardShadowElevation: Dp
    @Composable get() = if (isDark) 0.dp else 2.dp


// onPrimaryContainer som statisk par: AiExportScreen bruger TextBlue i buildAnnotatedString.
val TextBlueLight = Color(0xFF0B3A80)
val TextBlueDark = Color(0xFFBFDCFF)
val TextBlue: Color
    @Composable
    get() = if (isDark) TextBlueDark else TextBlueLight

val PureWhite: Color
    @Composable get() = MaterialTheme.colorScheme.onTertiary


/** Subtil 1dp overkant på sticky bund-bars i mørkt tema. */
@Composable
fun Modifier.footerTopEdge(): Modifier {
    if (!isDark) return this
    val color = MaterialTheme.colorScheme.outline
    return this.drawWithContent {
        drawContent()
        val stroke = 1.dp.toPx()
        drawLine(
            color = color,
            start = Offset(0f, stroke / 2f),
            end = Offset(size.width, stroke / 2f),
            strokeWidth = stroke
        )
    }
}


val LogoTile: Color
    @Composable get() = MaterialTheme.colorScheme.primary


val IronLogCompactShape = RoundedCornerShape(6.dp)

val NeutralActionContainer: Color
    @Composable get() = MaterialTheme.colorScheme.secondaryContainer

val SignalGreenOnTint: Color
    @Composable get() = MaterialTheme.colorScheme.onTertiaryContainer
val SignalAmberOnTint: Color
    @Composable get() = onWarningContainer
val SignalRedOnTint: Color
    @Composable get() = MaterialTheme.colorScheme.onErrorContainer

val SelectionBlueOnTint: Color
    @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer

@Composable
fun blockAccent(block: BlockType): Color = when (block) {
    BlockType.ACCUMULATION -> MaterialTheme.colorScheme.primaryContainer
    BlockType.INTENSIFICATION -> warningContainer
    BlockType.PEAK -> MaterialTheme.colorScheme.errorContainer
    BlockType.DELOAD -> MaterialTheme.colorScheme.tertiaryContainer
}

@Composable
fun blockAccentContent(): Color = MaterialTheme.colorScheme.onSurface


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
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalAmberOnTint, null)
    }
    SignalRole.DANGER -> MaterialTheme.colorScheme.error.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalRedOnTint, null)
    }
    SignalRole.NEUTRAL -> SignalPalette(
        base = MaterialTheme.colorScheme.onSurfaceVariant,
        tint = MaterialTheme.colorScheme.surfaceVariant,
        onTint = MaterialTheme.colorScheme.onSurfaceVariant,
        border = ControlBorder
    )
}

@Composable
fun volumeRampColor(progress: Float): Color {
    val scheme = MaterialTheme.colorScheme
    val low = scheme.error
    val mid = warning
    val high = scheme.tertiary
    return when {
        progress <= 0f -> scheme.onSurface.copy(alpha = 0.7f)
        progress > 1.3f -> warning
        progress < 0.5f -> lerp(low, mid, progress * 2f)
        else -> lerp(mid, high, ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f))
    }
}

/** Farve for muskel-heatmap celle baseret på [intensity]. */
@Composable
fun heatRampColor(intensity: Float, emptyColor: Color): Color {
    val scheme = MaterialTheme.colorScheme
    val low = scheme.error
    val mid = warning
    val high = scheme.tertiary
    return when {
        intensity <= 0f -> emptyColor
        intensity < 0.5f -> lerp(low, mid, intensity * 2f)
        else -> lerp(mid, high, (intensity - 0.5f) * 2f)
    }
}

fun signalRoleForDelta(delta: Double, higherIsBetter: Boolean = true): SignalRole = when {
    delta > 0.0 -> if (higherIsBetter) SignalRole.SUCCESS else SignalRole.DANGER
    delta < 0.0 -> if (higherIsBetter) SignalRole.DANGER else SignalRole.SUCCESS
    else -> SignalRole.NEUTRAL
}


// ═════════════════════════════════════════════════════════════════
// MAIN THEME
// ═════════════════════════════════════════════════════════════════

internal val LocalIsDarkTheme = compositionLocalOf<Boolean?> { null }

private val isDark: Boolean
    @Composable get() = LocalIsDarkTheme.current ?: isSystemInDarkTheme()

@Composable
fun IronLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IronLogTypography,
            shapes = IronLogShapes,
            content = content
        )
    }
}