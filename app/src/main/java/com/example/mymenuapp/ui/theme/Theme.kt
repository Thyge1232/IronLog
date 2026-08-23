package com.example.mymenuapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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

/**
 * `outlineVariant` in both schemes — the hairline that separates rows inside a card.
 *
 * It used to be `LightGray @0.5` in light and `GraphiteDark` in dark, which measured **1.21:1**
 * and **1.19:1** against their own surfaces. That is not a faint line, it is no line: the
 * builder's command centre read as one slab rather than five separate rows, and the same
 * failure had already been found and fixed twice under other names — the badge outline (1.15 /
 * 1.03) and the grid's column rules (1.12 / 1.04), both landed on SlateGray. Four call sites
 * reaching past a token is the token being wrong, so the fix is here and not at any of them.
 *
 * SlateGray at full strength measures 4.83:1 light / 3.60:1 dark and reads as a rule, not a
 * separator — right for a key border you must perceive to operate the control, too loud for a
 * row divider. At 0.65 it composites to #9FA3AC on white and #4F535C on #1A1A1A:
 *
 *   light  #9FA3AC vs surface #FFFFFF = 2.53:1
 *   dark   #4F535C vs surface #1A1A1A = 2.26:1
 *
 * Roughly double the old value in both themes, and deliberately under 3:1: WCAG 1.4.11 governs
 * boundaries you need in order to identify a control, and these rows identify themselves by
 * their icon, label and chevron. The bar here is "visible as a separation".
 *
 * **Draw dividers at 1dp, not 0.5dp.** At this device's 2.75 px/dp a half-dp line is 1.4px, so
 * it is antialiased into a blend of line and background and renders weaker than any number
 * computed from the token. Same trap as measuring the numpad against `surface` while
 * `tonalElevation` was tinting it: a token value is not a rendered value.
 */
val DividerHairline = SlateGray.copy(alpha = 0.65f)
val DarkGray = Color(0xFF4B5563)
val Charcoal = Color(0xFF111827)
val SurfaceLight = Color(0xFFFFFFFF)
val ChartBlue = Color(0xFF2563EB)
// Data-series color. Was 0xFFF97316 (= SignalOrange) which collided with the
// fatigue sentiment + amber thresholds (K12: signal colors reserved for status).
// Now reuses the neutral blue data token; primary is NOT a signal color (K12),
// so blue data lines do not conflict with status semantics. Static val matches
// the existing theme handling of SignalGreen/SignalOrange (no dark variant).
val ChartLine = ChartBlue

// #3 (v2): sleep debt får en ikke-signal hue (K12). Teal har afvigende luminans og
// deuteranopi-separation fra SignalOrange; dash bevares som kanal 2.
// Light teal-700 ≈ 4,9:1 på hvid; dark teal-400 ≈ 8:1 på #1A1A1A (non-text ≥3:1 OK).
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
    // Every dialog in the app was lavender, and this is why. Neither scheme set any
    // surfaceContainer* token, so M3 fell back to its own baseline neutral — which is
    // purple-tinted — for all five. AlertDialog takes its containerColor from
    // surfaceContainerHigh, and none of the app's dialog call sites override it, so all of them
    // inherited the tint at once against an app that is otherwise blue and graphite. The
    // ModalBottomSheet calls escaped only because they each pass `containerColor = surface`
    // explicitly.
    //
    // Defined here rather than overridden at ~8 call sites: the same reasoning as
    // DividerHairline above, and it also covers the surfaces nobody remembered to check —
    // menus, and anything else M3 resolves through this ramp.
    //
    // The ramp is the app's own greys. surfaceContainer equals surfaceVariant and
    // surfaceContainerLowest equals surface, so the middle of the ramp lands on values already
    // on screen; only the two ends are new.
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
    // The missing rung: below bodyMedium there was no proportional style at all, so short prose
    // had a choice between 14sp Inter and 11sp JetBrains Mono, and kept picking the mono. Nine
    // call sites already asked for bodySmall and got M3's own default family — neither Inter nor
    // JetBrains Mono — because nothing here defined it. Six of them change font as a result of
    // this line; the three that pass fontFamily = DataFontFamily explicitly are unaffected.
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
        fontFamily = DataFontFamily, // JetBrains Mono til tal og tags
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = DataFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    )
)

val IronLogLabelMicro = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 8.sp,
    lineHeight = 10.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum"
)

// Conscious override of the previous 10sp decision (K5 scope-distinction: this
// is a new consistency decision, not a bug-fix). 10sp collapsed under gym glare;
// 12sp is the smallest size that survives distance + reflection while staying a
// chart-axis tier (still below labelMedium body). Contrast was already onSurface
// in the screens (the audit's "onSurfaceVariant/AA-fail" claim was wrong), so
// only size changes here.
val IronLogAxisLabel = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = "tnum"
)

/**
 * The set cell's value tier — the kg, reps and RPE the lifter reads mid-session.
 *
 * History, because the number has now moved twice and the second move undoes part of the
 * first. Audit #2 raised it from `bodyLarge` (16sp) to **20sp**, on the grounds that 16sp
 * failed a "≥20sp at arm's length, under fatigue and glare" requirement. That reasoning is
 * sound and is why this is not going back to 16.
 *
 * But 20sp made it 25% LARGER than the exercise name beside it (`RowTitle` = `bodyLarge`,
 * 16sp), so each row's three numbers out-weighed the title identifying the row, three times
 * over. Reported from the phone as the numbers looking too big.
 *
 * **18sp is the owner's call** between the two pressures: still well above `bodyLarge`, so
 * the gym-distance argument survives, and no longer heavier than the name it sits under.
 * `lineHeight` stays 24sp — the row's height is driven by `SetRowHeight`, not by this, and
 * loosening the ratio costs nothing here.
 */
val IronLogCellValue = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    fontFeatureSettings = "tnum"
)

// Volume Cockpit's "Total Targets" hero — the one data tier above IronLogCellValue.
// The external rewrite shipped it as `titleLarge.copy(fontSize = 24.sp)`, which K13
// exists to catch: a size at a call site is a tier nobody else can find. lineHeight
// 26sp matches what the copy inherited from titleLarge, so the token is pixel-identical.
val IronLogHeroValue = TextStyle(
    fontFamily = DataFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 26.sp
)

// #2 (audit): set-cell value tier. bodyLarge (16sp) failed the >=20sp gym-distance
// requirement; raw fontSize in the cell would violate K13, so a named token is the
// SSOT-safe fix. DataFont mono + tnum like the other data tiers.


// ═════════════════════════════════════════════════════════════════
// SHAPES
// ═════════════════════════════════════════════════════════════════

private val IronLogShapes = androidx.compose.material3.Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

val PrimaryActionHeight = 56.dp
val SecondaryActionHeight = 48.dp
val CellHeight = 44.dp
val SetRowHeight = 56.dp
val ChipMinHeight = 38.dp

const val HighlightAlpha = 0.15f

/**
 * The state layer under a finger — currently [RepeatablePressBox], the app's only control built
 * on a raw `pointerInput` and therefore the only one with no `indication` of its own.
 *
 * Its own token rather than [HighlightAlpha], which was the first thing tried. That constant is
 * 0.15 and its five other call sites all lay it over `primary` — a saturated blue, where 15% is
 * plenty to read as a focus tint. Over `onSurfaceVariant`, which is a grey, the same 15%
 * measured **1.31:1** in dark and **1.29:1** in light against the card it sits on. That is barely
 * above the 1.21:1 this file calls "not a faint line, it is no line" three notes further up, and
 * it would have shipped a press highlight that is technically present and practically absent —
 * the exact failure this control already had, re-created one layer down.
 *
 * 0.50 composites to #61646A on the dark card (#262626) and #959AA4 on the light one (#F3F4F6):
 *
 *   dark   2.55:1
 *   light  2.57:1
 *
 * One value for both themes, which is worth noting because [RestDayMarkerAlpha] needed two — a
 * grey overlay moves the surface in the SAME direction in both schemes (toward the mid-grey it
 * is), so unlike a fixed foreground colour it does not have to be split.
 *
 * Deliberately under 3:1, on the same reasoning [DividerHairline] records: WCAG 1.4.11 governs
 * boundaries you need in order to IDENTIFY a control, and this control is identified by its icon
 * and its 48dp target, both of which are there before the finger arrives. The bar here is
 * "perceivable as a change of state", and ~2.5:1 is where this app has already settled that
 * question once.
 *
 * The honest caveat: a thumb covers most of a 48dp target, so this is the SECOND channel. The
 * haptic is the one that actually answers "did my tap land" while the finger is down; the
 * highlight answers it for the eye that arrives a moment later, and for anyone who has haptics
 * turned off at the system level.
 */
const val PressedStateAlpha = 0.50f

/**
 * A value the app is SUGGESTING rather than one the lifter has entered.
 *
 * Two screens show this and neither could read it. The log screen's set cell dimmed the
 * programmed target to `onSurface` at 0.3 — measured **1.94:1** in light, **2.57:1** in dark —
 * and the builder's cell used `onSurfaceVariant` at 0.5, at **2.55:1**. Same concept, two
 * recipes, both under the 4.5:1 floor for text this size (`IronLogCellValue` is 20sp, below
 * WCAG's 24sp large-text threshold, so no exemption applies).
 *
 * That mattered more here than a contrast number usually does: the placeholder IS the target
 * weight, reps or RPE — the number the lifter reads to know what to load, in a gym, under
 * fatigue, often at arm's length. It was the faintest text in the app.
 *
 * 0.60 on `onSurface`, measured on both screens' backgrounds: 4.68:1 / 6.41:1 on the log
 * cell's surface, 4.52:1 / 5.92:1 on the builder cell's surfaceVariant. The FontWeight
 * difference (Normal against the entered value's Bold) stays — it was always meant to carry
 * the distinction WITH the alpha rather than instead of it, and now it has to.
 */
const val PlaceholderAlpha = 0.60f

/**
 * The date strip's "no session this day" dash.
 *
 * It was `onSurfaceVariant` at 0.45, measured **2.30:1** light and **2.33:1** dark against the
 * strip's own `surfaceVariant`. That is under the 4.5:1 floor and under even the 3:1 non-text
 * one — and no large-text exemption applies, because [IronLogLabelMicro] is 8sp and bold buys
 * nothing at that size.
 *
 * The fix is alpha and not size on purpose. The cell stacks day name, date and label inside 48dp
 * and measures 123px of content in a 132px box — 3.3dp of slack in the whole thing — so growing
 * the type is the one lever that is not available here. The owner made that a standing rule for
 * this screen.
 *
 * 0.75 composites to #666E7A on `#F3F4F6` (**4.68:1**) and 0.85 to #8A909A on `#262626`
 * (**4.71:1**). Two values rather than one because a single alpha cannot clear the bar in both
 * schemes: `onSurfaceVariant` is a dark grey in light and a light grey in dark, so the same
 * fraction moves it in opposite directions relative to its own surface.
 *
 * It stays deliberately weaker than the day-type label beside it (9.37:1 light) — the dash means
 * "nothing here" and should not read as loudly as a day that has a session. In dark that ranking
 * narrows (4.71 against 5.96) and is close to flat; that is the cost of clearing 4.5:1 there, and
 * it was taken knowingly.
 */
val RestDayMarkerAlpha: Float
    @Composable get() = if (isDark) 0.85f else 0.75f


val ScreenPadding = 16.dp
val SheetPadding = 20.dp
val DialogPadding = 24.dp
val EmptyStatePadding = 32.dp
val BottomBarPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
val SheetFooterPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 16.dp)
val AccentBarWidth = 4.dp
val RowPaddingCompact = 8.dp


val CardHairlineLight = MediumGray     // #9CA3AF ≈ 2.1:1 mod background (synlig, ikke hård)
val CardHairlineDark = GraphiteLight   // #4B5563 (synlig på mørkt surfaceVariant)
val CardHairline: Color
    @Composable
    get() = if (isDark) CardHairlineDark else CardHairlineLight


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


// BLD-10: menufladen er 1,18:1 mod den scrimmede række i mørkt tema, og INGEN flade i paletten
// lukker det — der skal ~#5E5E5E til for 3:1, mod surfaceContainerHighest #2E2E2E = 1,43:1.
// Kanten måler 4,02:1 mod grunden og 3,41:1 mod menuens egen flade. `outline` (#374151) blev
// målt og fravalgt: 1,89:1 / 1,60:1. Lys får ingen kant — den er 3,60:1 efter BLD-07.
val MenuBorder: BorderStroke?
    @Composable
    get() = if (isDark) BorderStroke(1.dp, SlateGray) else null

/**
 * The top edge of a sticky footer bar, in dark mode only.
 *
 * The app has four of these — the post-session report, the exercise editor, the custom-progression
 * sheet and the program builder — and all four separated from the page by `shadowElevation = 8.dp`
 * alone. A shadow is a gradient of black, and on `background` #0F0F0F there is nothing left for it
 * to darken: measured on a recorded render, the footer sits at **1.10:1** against the page and the
 * shadow is not perceptible. Content scrolling under the bar therefore reads as cut off rather
 * than as continuing beneath it. Light is unaffected at 1.19:1 plus a shadow that does register.
 *
 * Colour is not the lever, for the same reason [MenuBorder] records: no surface in the palette
 * clears 3:1 against #0F0F0F — `surfaceContainerHigh` #262626 measures 1.27:1 — so the separation
 * has to be a line. SlateGray measures **3.60:1** against the footer's own #1A1A1A, the same value
 * and the same token BLD-10 landed on for the menu.
 *
 * Drawn with `drawWithContent` rather than `Surface(border = …)`: a full border on a full-width bar
 * puts 1px verticals at both screen edges and a line under the navigation inset. Only the top edge
 * is wanted, and only that edge is drawn. 1dp, not 0.5dp — at 2.75 px/dp a half-dp line antialiases
 * to something weaker than any number computed from the token.
 *
 * The count above is the state `c5ddc28` found. Configure Volume is the FIFTH bar and was
 * simply missed by that commit; it joined 2026-08-21 (MS-07), after the measurement.
 */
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


/**
 * The "IL" mark in the top bar: a filled tile with the glyph knocked out of it.
 *
 * This used to pin ONE blue (`SteelBlue`) across both themes, on the grounds that white on
 * dark `primary` (#3B82F6) measures only 3.68:1 and the glyph is 11sp. That reasoning was
 * right about the TEXT and wrong about the lever: pinning the container made the container
 * the odd one out. In dark mode the top bar then showed three blues within 40dp — the tile
 * at #2563EB (**3.37:1** against surface, a dull block), the accent bar 4dp away at
 * primary #3B82F6 (4.73:1), and the subtitle at TextBlue #93C5FD (9.65:1). In light mode the
 * tile and the bar were the same colour, so the mismatch existed only in dark. Reported from
 * the phone as "the logo looks strange in dark mode", which is exactly what it was.
 *
 * A logo does not need one hex across themes; it needs one IDENTITY. So the tile inverts the
 * way M3 inverts a container: dark field with a white glyph in light, light field with a dark
 * glyph in dark. The glyph goes from 5.17:1 to **9.65:1**, and the tile lands in the same
 * brightness family as the bar and subtitle beside it instead of below both.
 */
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


/**
 * A compact container tier between [IronLogShapes]'s `small` (4dp) and `medium` (8dp).
 *
 * Eight call sites in five files wrote `RoundedCornerShape(6.dp)` by hand: the AI-export and
 * analytics exercise rows, the copy sheet's day-type tag, the survey's two segmented controls
 * and the builder's preview chip. Six distinct elements, all of them small containers, all
 * choosing the same off-scale value — that is a tier someone meant, not drift, and the only
 * thing missing was a name to look it up by. Naming it changes no pixels; it just stops the
 * ninth call site from having to guess.
 */
val IronLogCompactShape = RoundedCornerShape(6.dp)

// P-08: neutral handlingsflade til den næstvigtigste handling på en skærm
// ("Create Program"), der skal skille sig ud fra baggrunden UDEN at blive et
// andet solidt blåt element (P-03.2 / K23: kun ét solidt primary pr. skærm).
//
// FIX-P08-B: værdien er DÆMPET fra det tema-bevidste Graphite/LightGray-par til
// én enkelt gray-500. Det gamle par overopfyldte AC1's gulv på 3:1 med 8,70:1
// (light) og 13,01:1 (dark), og præcis det overskud betalte P-08 AC3: målt som
// arealmiddel over elementets fodaftryk var FAB'en skærmens tungeste element i
// BEGGE temaer (1,07–1,09× i light, 2,63–2,78× i dark), ikke "Continue".
//
// SlateGray rammer begge krav i begge temaer med ÉN værdi, og gør dermed både
// splittet og `isSystemInDarkTheme()`-getteren overflødig:
//   light: SlateGray #6B7280 mod background #E9ECF0 = 4,08:1 (AC1 ≥3:1)
//   dark:  SlateGray #6B7280 mod background #0F0F0F = 3,97:1 (AC1 ≥3:1)
//   label: PureWhite #FFFFFF mod SlateGray          = 4,83:1 (AC2 ≥4,5:1)
//
// To fælder, begge målt:
//   - Labelen SKAL være PureWhite. `OffWhite` (#F3F4F6) måler kun 4,39:1 på
//     denne flade og FEJLER AC2 — og i dark er `onSurface` netop OffWhite.
//   - Gå ikke til gray-600 #4B5563 for at vinde AC3 tydeligere: den måler
//     2,54:1 mod dark background og fejler AC1.
// Derfor heller ikke M3-rollen `secondary`/`onSecondary`: den er Graphite i
// light, men GraphiteLight (#4B5563) i dark = 2,53:1, altså samme fejl.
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

// K12 extension (SSOT): a signal-colored FOREGROUND (text OR icon) sitting on
// its own signal-tint container must use these theme-aware "on-tint" shades,
// never the raw signal val. Raw signal foreground on a 12-15% signal tint fails
// WCAG — text AA 4.5:1 AND icon non-text 3:1 — because foreground and
// background share a hue (measured: raw SignalGreen text on green-15% tint ≈
// 2.8:1 light; raw icon on green-12% tint ≈ 2.9:1). Light = signal-800s, dark =
// signal-400s: hue (scan-ability) preserved, contrast cleared both themes.
// Container tints stay RAW signal (.copy(alpha)) — ONLY the foreground migrates.
// Consumed by TokenTierBar (FIX 1) + ReadinessSynthesisBadge / CoachCornerCard /
// PostSessionFlash delta badge (FIX 1b).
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

// PSM-01: the blue selection fill is the one tint that never got this treatment, and it failed
// the same way the four above did — `primary` on `primaryContainer` measured 4.24:1 light and
// 3.13:1 dark, so the ordinary selection was less legible than the amber one flagging a bad
// reading. Light follows the 800-rule above. Dark does NOT take the 400: `primaryContainer` in
// dark is a solid navy (#1E3A5F), not a 12 % tint, so it needs a lighter foreground than a tint
// does — blue-400 lands near 4:1 on it, blue-200 clears 8:1.
val SelectionBlueOnTintLight = Color(0xFF1E40AF) // blue-800 -> 7.15:1 on #DBEAFE
val SelectionBlueOnTintDark  = Color(0xFFBFDBFE) // blue-200 -> 8.10:1 on #1E3A5F
val SelectionBlueOnTint: Color
    @Composable
    get() = if (isDark) SelectionBlueOnTintDark else SelectionBlueOnTintLight


// ═════════════════════════════════════════════════════════════════
// SEMANTIC ROLES
// ═════════════════════════════════════════════════════════════════
//
// Everything above this line names a colour by how it looks. That left every call site
// deciding for itself what green meant, and the decision was usually a boolean — which is
// one state short. `KgDeltaChip(positive = delta > 0.0)` rendered a loss and a dead heat
// identically, and when the chip was refactored the red branch simply vanished with nothing
// to catch it: no name in the palette had ever claimed to mean "worse".
//
// A role says what a number MEANS. The palette stays where it is; this is the layer that
// maps meaning onto it. Components take a role, never a colour and never a boolean.

/** What a value signifies, independent of which colour ends up expressing it. */
enum class SignalRole { SUCCESS, WARNING, DANGER, NEUTRAL }

/**
 * The three colours a role needs, plus an optional outline.
 *
 * [base] is the raw signal, for borders, icons and full-strength marks. [tint] is that colour at
 * the standard container alpha — both forms are here because the app already used both, at two
 * different alphas, decided per call site.
 */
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
    // Amber, not orange. Both were in use for this meaning — orange in analytics, amber in the
    // log and the builder — and orange is also the stress series on the readiness chart, which
    // the theme's own K12 note says a status colour must never be. Amber takes the role; orange
    // keeps the chart and stops being a status colour at all.
    SignalRole.WARNING -> SignalAmber.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalAmberOnTint, null)
    }
    // colorScheme.error rather than SignalRed: it resolves to SignalRed in light and to the
    // lighter SignalRedDark in dark, where full-strength red on a near-black surface is harsh.
    SignalRole.DANGER -> MaterialTheme.colorScheme.error.let {
        SignalPalette(it, it.copy(alpha = SIGNAL_TINT_ALPHA), SignalRedOnTint, null)
    }
    // Neutral is deliberately not a tint: "no signal" should not compete with the ones that
    // carry meaning. It gets an outline instead so the chip still reads as a chip.
    //
    // PSM-13: ControlBorder, not outlineVariant. The neutral fill IS surfaceVariant, so on a
    // surfaceVariant tile the fill measures 1.00:1 and the border is the only boundary there
    // is — and outlineVariant measured 2.39:1 light / 2.09:1 dark, under 1.4.11's 3:1.
    // ControlBorder measures 6.87:1 / 5.96:1. Raising outlineVariant instead was rejected: it
    // needs alpha 0.80 light / 1.00 dark to clear 3:1, which moves every row divider in the app.
    SignalRole.NEUTRAL -> SignalPalette(
        base = MaterialTheme.colorScheme.onSurfaceVariant,
        tint = MaterialTheme.colorScheme.surfaceVariant,
        onTint = MaterialTheme.colorScheme.onSurfaceVariant,
        border = ControlBorder
    )
}

/**
 * The readiness verdict's tone is the same idea arrived at from the domain side. Mapping it here
 * keeps one set of colours rather than the two that had drifted apart.
 */
/**
 * Colour for a volume bar at [progress] of its target, where 1.0 is on target.
 *
 * Deliberately not a [SignalRole]: this is a continuous ramp, not a discrete status. Red, yellow,
 * green and orange are stops on one scale from untrained to past target, and two of them are only
 * ever seen interpolated. Forcing it onto roles would also collapse the separation the bar depends
 * on — WARNING is amber, a few degrees from the yellow in the middle of the ramp, so "over target"
 * would read as "nearly there".
 *
 * Lives here because the logging screen's muscle bar and the builder's volume bar had a copy each,
 * identical down to the thresholds, in two files that no longer change together.
 *
 * The stops are theme-aware for the same reason [heatRampColor]'s are, mirrored: that ramp failed
 * against the DARK track and got 400/500-level stops there; this one failed against the LIGHT
 * track (surfaceVariant #F3F4F6) and gets 700-level stops there. Found by the builder-side audit
 * (docs/planned-volume-audit.md): the 500-level fill measured 1.74:1 at the yellow midpoint —
 * the state a bar mostly sits in mid-rotation — and 2.55:1 for over-target orange, both under
 * the 3:1 boundary floor, and confirmed on the phone where three of the five visible bars of the
 * user's real data sat between 1.92:1 and 2.85:1. Dark passed everywhere (3.56:1 worst) and is
 * untouched.
 *
 * A darker track was measured and rejected: clearing 3:1 against 500-level yellow needs a track
 * at least as dark as #4B5563 — a near-graphite stripe across the full width of a light screen,
 * paid on every bar including empty ones. Darkening the fill keeps the ramp and the track.
 *
 * Worst point on the ENTIRE light continuum is now 4.47:1 (the yellow-700 midpoint) — measured
 * across the interpolation, not just at the stops, because a lerp's worst point is usually
 * between them.
 *
 * The light stops equal [heatRampColor]'s light stops today, but are owned separately on
 * purpose — the two ramps are deliberately un-merged (see the comment above heatRampColor), and
 * sharing constants would let a heat retune silently retune this bar.
 */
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

// UI2-#14: heatmap-rampen. Boede som en privat `heatColor()` nederst i
// AnalyticsScreen.kt med tre hardkodede hex-værdier — altså præcis den dublet
// volumeRampColor blev flyttet hertil for at fjerne, bare i et tredje eksemplar.
//
// Den er IKKE slået sammen med volumeRampColor, og det er med vilje:
//
//  - Heatmappet klamper sin input (`coerceIn(0f, 1.0f)` i MuscleHeatmapRow), så
//    over-target findes ikke på skalaen. volumeRampColor har `> 1.3f ->
//    SignalOrange`. At forene dem ville tilføje en tilstand heatmappet aldrig
//    har haft — en adfærdsændring, ikke en oprydning. Ejeren valgte at beholde
//    klampen 2026-08-10.
//  - Heatmappets stop er FLADER man skal kunne skelne fra deres egen bane;
//    volumebarens er tynde streger. De to har forskellige kontrastkrav.
//
// Farverne var 700-niveau i begge temaer, og kommentaren ved siden af dem
// ("~5,7:1 mod hvid") røber hvorfor: de blev kun målt mod light mode. Målt mod
// mørk surfaceVariant (#262626) lå hele rampen mellem 2,34:1 og 3,07:1, altså
// under 3:1-gulvet med den røde ende — den værste tilstand — nederst.
//
// Dark bruger nu 400/500-niveau. Dårligste stop på hele rampen: 4,47:1 i light
// (uændret), 5,47:1 i dark. SignalRedDark og SignalYellow er eksisterende
// tokens; kun det grønne 500-trin er nyt.
private val HeatLowLight = Color(0xFFB91C1C)
private val HeatMidLight = Color(0xFFA16207)
private val HeatHighLight = Color(0xFF15803D)
private val HeatLowDark = SignalRedDark
private val HeatMidDark = SignalYellow
private val HeatHighDark = Color(0xFF22C55E)

/**
 * Colour for a muscle-heatmap cell at [intensity] of its weekly target, where
 * 1.0 is on target. [emptyColor] is returned at zero so the caller decides what
 * "nothing logged" looks like against its own track.
 */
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

/**
 * The role a signed number carries.
 *
 * [higherIsBetter] exists because the app has both kinds: more kilos on the bar is progress,
 * a larger form gap is fatigue. Passing the direction at the call site keeps the decision
 * where the meaning is, instead of leaving each chip to pick a colour.
 *
 * Zero is [SignalRole.NEUTRAL], not success — matching a previous best is not beating it.
 */
fun signalRoleForDelta(delta: Double, higherIsBetter: Boolean = true): SignalRole = when {
    delta > 0.0 -> if (higherIsBetter) SignalRole.SUCCESS else SignalRole.DANGER
    delta < 0.0 -> if (higherIsBetter) SignalRole.DANGER else SignalRole.SUCCESS
    else -> SignalRole.NEUTRAL
}


// ═════════════════════════════════════════════════════════════════
// MAIN THEME
// ═════════════════════════════════════════════════════════════════

/**
 * Whether the app is currently drawing its dark palette.
 *
 * AC10: every colour accessor in this file used to ask `isSystemInDarkTheme()` directly, which
 * made them answer to the *system* rather than to the theme actually in force. That was
 * invisible while the app only ever followed the system — and would have broken the moment it
 * stopped, leaving a forced-light app with a dark hairline, dark chart ramps and a dark logo
 * tile. Fifteen accessors, each wrong in its own small way.
 *
 * Null means "nobody has said", which happens in a `@Preview` or any composable outside
 * [IronLogTheme]; then the system's answer is still the right one.
 */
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