package com.example.mymenuapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.mymenuapp.domain.ReadinessTone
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

// ═════════════════════════════════════════════════════════════════
// COLOR TOKENS
// ═════════════════════════════════════════════════════════════════

val SteelBlue = Color(0xFF2563EB)
val SteelBlueDark = Color(0xFF1D4ED8)
val SteelBlueLight = Color(0xFF3B82F6)
val Graphite = Color(0xFF374151)
val GraphiteLight = Color(0xFF4B5563)
val GraphiteDark = Color(0xFF1F2937)
val SignalOrange = Color(0xFFF97316)
val SignalRed = Color(0xFFDC2626)
val SignalRedDark = Color(0xFFF87171)
val SignalGreen = Color(0xFF16A34A)
val SignalAmber = Color(0xFFF59E0B)
val SignalYellow = Color(0xFFEAB308)
val PureWhite = Color(0xFFFFFFFF)

val OffWhite = Color(0xFFF3F4F6)
val SurfaceVariantLight = Color(0xFFF3F4F6)
val LightGray = Color(0xFFD1D5DB)
val MediumGray = Color(0xFF9CA3AF)
// FIX-P08-B: gray-500 — den manglende sprosse mellem MediumGray (gray-400) og
// GraphiteLight/DarkGray (gray-600) på den Tailwind-grå vals paletten allerede
// bruger. Ingen ny hue; en udfyldt sprosse i en eksisterende vals.
val SlateGray = Color(0xFF6B7280)

/** outlineVariant i begge temaer — adskiller rækker i kort (1dp DividerHairline). */
val DividerHairline = SlateGray.copy(alpha = 0.65f)
val DarkGray = Color(0xFF4B5563)
val Charcoal = Color(0xFF111827)
val SurfaceLight = Color(0xFFFFFFFF)
val ChartBlue = Color(0xFF2563EB)
// Data-seriefarve genbruger ChartBlue neutral token.
val ChartLine = ChartBlue

// Sleep debt farvetoken med god kontrast i begge temaer.
val ChartSleepLight = Color(0xFF0F766E)
val ChartSleepDark = Color(0xFF2DD4BF)
val ChartSleep: Color
    @Composable
    get() = if (isDark) ChartSleepDark else ChartSleepLight

// ═════════════════════════════════════════════════════════════════
// COLOR SCHEMES
// ═════════════════════════════════════════════════════════════════

private val LightColorScheme = lightColorScheme(
    primary = SteelBlue,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = SteelBlueDark,
    secondary = Graphite,
    onSecondary = PureWhite,
    secondaryContainer = GraphiteLight,
    onSecondaryContainer = PureWhite,
    tertiary = GraphiteLight,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFE5E7EB),
    onTertiaryContainer = GraphiteDark,
    background = Color(0xFFE9ECF0),
    onBackground = Charcoal,
    surface = SurfaceLight,
    onSurface = Charcoal,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Graphite,
    error = SignalRed,
    onError = PureWhite,
    outline = LightGray,
    outlineVariant = DividerHairline,
    inverseSurface = GraphiteDark,
    inverseOnSurface = PureWhite,
    // Tonal surfaceContainer-rampe forankret i neutrale gråtoner (undgår M3's lilla default).
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Color(0xFFF3F4F6),
    surfaceContainerHigh = Color(0xFFECEEF1),
    surfaceContainerHighest = Color(0xFFE5E7EB),
)

private val DarkColorScheme = darkColorScheme(
    primary = SteelBlueLight,
    onPrimary = Charcoal,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = GraphiteLight,
    onSecondary = PureWhite,
    secondaryContainer = GraphiteDark,
    onSecondaryContainer = PureWhite,
    tertiary = GraphiteLight,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFF374151),
    onTertiaryContainer = OffWhite,
    background = Color(0xFF0F0F0F),
    onBackground = OffWhite,
    surface = Color(0xFF1A1A1A),
    onSurface = OffWhite,
    surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = MediumGray,
    error = SignalRedDark,
    onError = Color(0xFF450A0A),
    outline = Graphite,
    outlineVariant = DividerHairline,
    inverseSurface = OffWhite,
    inverseOnSurface = Charcoal,
    surfaceContainerLowest = Color(0xFF0F0F0F),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF2E2E2E),
)

// ═════════════════════════════════════════════════════════════════
// TYPOGRAPHY CONFIGURATION
// ═════════════════════════════════════════════════════════════════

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


// ═════════════════════════════════════════════════════════════════
// SHAPES
// ═════════════════════════════════════════════════════════════════

private val IronLogShapes = androidx.compose.material3.Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val DialogShape = RoundedCornerShape(28.dp)
val PillShape = CircleShape
val SheetSectionShape = RoundedCornerShape(16.dp)
val SheetGutter = 20.dp

/** Sheetflade: lys = lowest, mørk = container (#1F1F1F). */
val SheetContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest

/** Sektionsflade: lys = container + skygge, mørk = high (#262626). */
val SheetSectionContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer

/** Indlejret datapanel i en sektion: lys = variant (#F3F4F6), mørk = low (#1A1A1A). */
val SheetInsetContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant

/** Dialogflade: lys = lowest, mørk = high (#262626). */
val DialogContainer: Color
    @Composable get() = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest

/** Scrim: 0,40 lyst / 0,60 mørkt. */
val SheetScrim: Color
    @Composable get() = Color.Black.copy(alpha = if (isDark) 0.60f else 0.40f)

val PrimaryActionHeight = 56.dp
val SecondaryActionHeight = 48.dp
val CellHeight = 44.dp
val SetRowHeight = 56.dp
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


val CardHairlineLight = LightGray.copy(alpha = 0.65f)
val CardHairlineDark = Graphite.copy(alpha = 0.55f)
val CardHairline: Color
    @Composable
    get() = if (isDark) CardHairlineDark else CardHairlineLight


/** Kortskygge: kun lyst tema; usynlig på #0F0F0F. Se DESIGN.md Elevation. */
val CardShadowElevation: Dp
    @Composable get() = if (isDark) 0.dp else 2.dp


val TextBlueLight = Color(0xFF1E40AF)
val TextBlueDark = Color(0xFF93C5FD)
val TextBlue: Color
    @Composable
    get() = if (isDark) TextBlueDark else TextBlueLight


val ControlBorderLight = DarkGray      // #4B5563 ≈ 7:1 mod surfaceVariant/background
val ControlBorderDark = MediumGray     // #9CA3AF ≈ 6:1 mod dark surfaceVariant/surface
val ControlBorder: Color
    @Composable
    get() = if (isDark) ControlBorderDark else ControlBorderLight


// MenuBorder kun i lyst tema; mørkt bæres af løftet flade + skygge. Se menuer-handoff.md MN-05.
val MenuBorder = BorderStroke(1.dp, SlateGray)

/** Subtil 1dp overkant på sticky bund-bars i mørkt tema. */
@Composable
fun Modifier.footerTopEdge(): Modifier {
    if (!isDark) return this
    val color = SlateGray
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


/** Topbarens "IL"-logo flise og glyf tilpasset begge temaer. */
val LogoTileLight = SteelBlue          // #2563EB — unchanged; white on it measures 5.17:1
val LogoTileDark = TextBlueDark        // #93C5FD — 9.65:1 against dark surface
val LogoTile: Color
    @Composable
    get() = if (isDark) LogoTileDark else LogoTileLight
val LogoGlyphLight = PureWhite
val LogoGlyphDark = Color(0xFF1A1A1A)  // the dark surface itself, knocked out of the tile
val LogoGlyph: Color
    @Composable
    get() = if (isDark) LogoGlyphDark else LogoGlyphLight


/** Afrundet form (6dp) til kompakte tags og preview-chips. */
val IronLogCompactShape = RoundedCornerShape(6.dp)

// P-08: Neutral handlingsflade (SlateGray) til sekundære handlinger (Create Program).
val NeutralActionContainer = SlateGray    // #6B7280
val NeutralActionContent = PureWhite      // #FFFFFF

val FatigueThreshold3Light = Color(0xFFA16207)   // yellow-700 (~4.5:1 on white)
val FatigueThreshold7Light = Color(0xFFB45309)   // amber-700  (~4.9:1 on white)
val FatigueThreshold3: Color
    @Composable
    get() = if (isDark) SignalYellow else FatigueThreshold3Light
val FatigueThreshold7: Color
    @Composable
    get() = if (isDark) SignalAmber else FatigueThreshold7Light

// K12: On-tint signalfarver til tekst og ikoner på 12-15% container tints.
val SignalGreenOnTintLight  = Color(0xFF166534) // green-800
val SignalGreenOnTintDark   = Color(0xFF4ADE80) // green-400
val SignalAmberOnTintLight  = Color(0xFF92400E) // amber-800
val SignalAmberOnTintDark   = Color(0xFFFBBF24) // amber-400
val SignalOrangeOnTintLight = Color(0xFF9A3412) // orange-800
val SignalOrangeOnTintDark  = Color(0xFFFB923C) // orange-400
val SignalRedOnTintLight    = Color(0xFF991B1B) // red-800   (NEW in 1b)
val SignalRedOnTintDark     = Color(0xFFF87171) // red-400   (NEW in 1b)
val SignalGreenOnTint: Color
    @Composable
    get() = if (isDark) SignalGreenOnTintDark else SignalGreenOnTintLight
val SignalAmberOnTint: Color
    @Composable
    get() = if (isDark) SignalAmberOnTintDark else SignalAmberOnTintLight
val SignalOrangeOnTint: Color
    @Composable
    get() = if (isDark) SignalOrangeOnTintDark else SignalOrangeOnTintLight
val SignalRedOnTint: Color
    @Composable
    get() = if (isDark) SignalRedOnTintDark else SignalRedOnTintLight

// PSM-01: On-tint blå tekstfarver til valgte elementer i begge temaer.
val SelectionBlueOnTintLight = Color(0xFF1E40AF) // blue-800 -> 7.15:1 on #DBEAFE
val SelectionBlueOnTintDark  = Color(0xFFBFDBFE) // blue-200 -> 8.10:1 on #1E3A5F
val SelectionBlueOnTint: Color
    @Composable
    get() = if (isDark) SelectionBlueOnTintDark else SelectionBlueOnTintLight

// Blokfarver til periodiseringsbåndet (målbillede v1): 200-niveau lyst, 900-niveau mørkt.
val BlockAccumulationLight = Color(0xFFBFDBFE)
val BlockAccumulationDark = Color(0xFF1D4ED8)
val BlockIntensificationLight = Color(0xFFFED7AA)
val BlockIntensificationDark = Color(0xFF7C2D12)
val BlockPeakLight = Color(0xFFFECACA)
val BlockPeakDark = Color(0xFF7F1D1D)
val BlockDeloadLight = Color(0xFFBBF7D0)
val BlockDeloadDark = Color(0xFF14532D)

@Composable
fun blockAccent(block: BlockType): Color = when (block) {
    BlockType.ACCUMULATION -> if (isDark) BlockAccumulationDark else BlockAccumulationLight
    BlockType.INTENSIFICATION -> if (isDark) BlockIntensificationDark else BlockIntensificationLight
    BlockType.PEAK -> if (isDark) BlockPeakDark else BlockPeakLight
    BlockType.DELOAD -> if (isDark) BlockDeloadDark else BlockDeloadLight
}

/** Tekst på [blockAccent]; hvid på 900-niveau, kul på 200-niveau (≥6,7:1). */
@Composable
fun blockAccentContent(): Color = if (isDark) PureWhite else Charcoal


// ═════════════════════════════════════════════════════════════════
// SEMANTIC ROLES: Knytning af betydning (SUCCESS/WARNING/etc.) til farver.
// ═════════════════════════════════════════════════════════════════

/** What a value signifies, independent of which colour ends up expressing it. */
enum class SignalRole { SUCCESS, WARNING, DANGER, NEUTRAL }

/** SignalPalette indeholder basis-, container-tint og onTint-farver for en rolle. */
@Immutable
data class SignalPalette(
    val base: Color,
    val tint: Color,
    val onTint: Color,
    val border: Color?
)

/** One alpha for every container tint. Analytics used 0.12 and the delta chips 0.15. */
private const val SIGNAL_TINT_ALPHA = 0.12f

@Composable
fun signalPalette(role: SignalRole): SignalPalette = when (role) {
    SignalRole.SUCCESS -> SignalGreen.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalGreenOnTint, null)
    }
    // Amber bruges til statusadvarsel for at undgå konflikt med stress-kurver.
    SignalRole.WARNING -> SignalAmber.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalAmberOnTint, null)
    }
    // colorScheme.error: SignalRed i lys og SignalRedDark i mørk.
    SignalRole.DANGER -> MaterialTheme.colorScheme.error.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalRedOnTint, null)
    }
    // Neutral har outline (ControlBorder) frem for fyld, så den ikke konkurrerer med statusfarver.
    SignalRole.NEUTRAL -> SignalPalette(
        base = MaterialTheme.colorScheme.onSurfaceVariant,
        tint = MaterialTheme.colorScheme.surfaceVariant,
        onTint = MaterialTheme.colorScheme.onSurfaceVariant,
        border = ControlBorder
    )
}

/** Farve for volumen-fremgangsbjælke på kontinuerlig skala. */
private val VolumeLowLight = Color(0xFFB91C1C)   // red-700
private val VolumeMidLight = Color(0xFFA16207)   // yellow-700
private val VolumeHighLight = Color(0xFF15803D)  // green-700
private val VolumeOverLight = Color(0xFFC2410C)  // orange-700, 4.71:1 vs the light track

@Composable
fun volumeRampColor(progress: Float): Color {
    val dark = isDark
    val low = if (dark) SignalRed else VolumeLowLight
    val mid = if (dark) SignalYellow else VolumeMidLight
    val high = if (dark) SignalGreen else VolumeHighLight
    val over = if (dark) SignalOrange else VolumeOverLight
    return when {
        progress <= 0f -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        progress > 1.3f -> over
        progress < 0.5f -> lerp(low, mid, progress * 2f)
        else -> lerp(mid, high, ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f))
    }
}

// Heatmap-farveskala med afstemte kontrastniveauer i begge temaer.
private val HeatLowLight = Color(0xFFB91C1C)
private val HeatMidLight = Color(0xFFA16207)
private val HeatHighLight = Color(0xFF15803D)
private val HeatLowDark = SignalRedDark
private val HeatMidDark = SignalYellow
private val HeatHighDark = Color(0xFF22C55E)

/** Farve for muskel-heatmap celle baseret på [intensity]. */
@Composable
fun heatRampColor(intensity: Float, emptyColor: Color): Color {
    val dark = isDark
    val low = if (dark) HeatLowDark else HeatLowLight
    val mid = if (dark) HeatMidDark else HeatMidLight
    val high = if (dark) HeatHighDark else HeatHighLight
    return when {
        intensity <= 0f -> emptyColor
        intensity < 0.5f -> lerp(low, mid, intensity * 2f)
        else -> lerp(mid, high, (intensity - 0.5f) * 2f)
    }
}

fun ReadinessTone.toSignalRole(): SignalRole = when (this) {
    ReadinessTone.ERROR -> SignalRole.DANGER
    ReadinessTone.WARN -> SignalRole.WARNING
    ReadinessTone.GOOD -> SignalRole.SUCCESS
    ReadinessTone.NEUTRAL -> SignalRole.NEUTRAL
}

/** Returnerer [SignalRole] for en numerisk delta baseret på [higherIsBetter]. */
fun signalRoleForDelta(delta: Double, higherIsBetter: Boolean = true): SignalRole = when {
    delta > 0.0 -> if (higherIsBetter) SignalRole.SUCCESS else SignalRole.DANGER
    delta < 0.0 -> if (higherIsBetter) SignalRole.DANGER else SignalRole.SUCCESS
    else -> SignalRole.NEUTRAL
}


// ═════════════════════════════════════════════════════════════════
// MAIN THEME
// ═════════════════════════════════════════════════════════════════

/** AC10: Kompositionstoken til temaets mørketilstand. */
internal val LocalIsDarkTheme = compositionLocalOf<Boolean?> { null }

private val isDark: Boolean
    @Composable get() = LocalIsDarkTheme.current ?: isSystemInDarkTheme()

@Composable
fun IronLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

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