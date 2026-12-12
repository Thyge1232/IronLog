package com.example.mymenuapp.nav

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.NavLabelMinFontSize
import com.example.mymenuapp.ui.theme.navigationBlue
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.reflect.KClass

internal val ExpandedCardBottomNavMinHeight = 620.dp

/** Routes that own the whole screen: the bottom bar is not drawn; the system inset still applies. */
internal val bottomNavHiddenScreens: List<KClass<*>> = listOf(
    Screen.Settings::class,
    Screen.Backup::class,
    Screen.AiExport::class,
    Screen.ProgramOverview::class
)

internal fun effectiveViewportHeightDp(windowHeightDp: Dp, fontScale: Float): Dp =
    windowHeightDp / fontScale.coerceAtLeast(1f)

internal fun shouldUseBottomNavHaze(
    showBottomBar: Boolean,
    onLog: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT
): Boolean = showBottomBar && !onLog && sdkInt >= Build.VERSION_CODES.S

internal fun bottomNavVisible(
    isOnStandaloneScreen: Boolean,
    isOnEditExercise: Boolean,
    isOnBuilderGraph: Boolean = false,
    builderNavHidden: Boolean = false,
    isExerciseCardExpanded: Boolean,
    isExerciseSelection: Boolean = false,
    isSessionFinished: Boolean = false,
    isNumpadOpen: Boolean = false,
    effectiveViewportHeight: Dp = ExpandedCardBottomNavMinHeight
): Boolean = when {
    // UX-005: øvelsesvalget i builderen er et fokusflow (DESIGN.md regel 10).
    isOnStandaloneScreen || isOnEditExercise || isExerciseSelection -> false
    // UX-011 / AP-28: post-session-rapport og ProgramOverview ejer hele skærmen.
    isSessionFinished || isOnBuilderGraph -> false
    // AP-12 / #145.3: højde-adaptiv bundnav ved udfoldet øvelseskort; skjules ved numpad eller lav/skaleret højde.
    isExerciseCardExpanded -> !isNumpadOpen && effectiveViewportHeight >= ExpandedCardBottomNavMinHeight
    else -> true
}

// A hidden AnimatedVisibility bar leaves a 0-height slot, so innerPadding drops to 0;
// without the inset, Settings/Backup/AiExport bottom content is drawn under the system bar.
internal fun bottomBarContentPadding(
    onLog: Boolean,
    showBottomBar: Boolean,
    scaffoldBottomPadding: Dp,
    navigationBarInset: Dp
): Dp = when {
    onLog -> 0.dp
    showBottomBar -> scaffoldBottomPadding
    else -> scaffoldBottomPadding.coerceAtLeast(navigationBarInset)
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun BottomNavBar(
    selectedTab: BottomNavDestination?,
    onTabClick: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val labelStyle = MaterialTheme.typography.labelSmall
    val labelMeasurer = rememberTextMeasurer()
    val labelMinFontSize = NavLabelMinFontSize
    val density = LocalDensity.current
    val containerWidthDp = rememberWindowWidthDp()
    val labelBudgetPx = with(density) {
        ((containerWidthDp - NavLabelSlotBudget) / bottomNavItems.size).toPx()
    }
    val labelFontSize = remember(labelStyle, labelMinFontSize, labelBudgetPx, density.fontScale) {
        sharedNavLabelFontSize(
            labels = bottomNavItems.map { it.label },
            maxFontSize = labelStyle.fontSize,
            minFontSize = labelMinFontSize,
            budgetPx = labelBudgetPx,
            measureWidthPx = { text, fontSize ->
                labelMeasurer.measure(
                    text = AnnotatedString(text),
                    style = labelStyle.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight(650),
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false
                ).size.width.toFloat()
            }
        )
    }
    val navColors = rememberIronLogNavColors()
    val hairlineColor = CardHairline
    val navSurface = navColors.containerColor
    val selectedIconColor = navColors.selectedIconColor
    val selectedTextColor = navColors.selectedTextColor
    val indicatorColor = navColors.indicatorColor
    val navModifier = modifier
        .then(
            if (hazeState != null) {
                Modifier.hazeEffect(
                    state = hazeState,
                    style = HazeMaterials.ultraThick(navSurface)
                )
            } else {
                Modifier
            }
        )
        .drawWithCache {
            val stroke = 1.dp.toPx()
            val y = stroke / 2f
            val start = Offset(0f, y)
            val end = Offset(size.width, y)
            onDrawWithContent {
                drawContent()
                drawLine(
                    color = hairlineColor,
                    start = start,
                    end = end,
                    strokeWidth = stroke
                )
            }
        }
    NavigationBar(
        modifier = navModifier,
        containerColor = if (hazeState != null) {
            navSurface.copy(alpha = BottomNavHazeOverlayAlpha)
        } else {
            navSurface.copy(alpha = BottomNavOpaqueAlpha)
        },
        tonalElevation = 0.dp
    ) {
        bottomNavItems.forEach { destination ->
            val isSelected = destination == selectedTab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabClick(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        // design-rules:allow GRID-4dp — R8:UI-007 2dp label inset prevents 1.3x edge clipping
                        modifier = Modifier.padding(horizontal = 2.dp),
                        style = labelStyle.copy(
                            fontSize = labelFontSize,
                            fontWeight = if (isSelected) FontWeight(650) else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = selectedIconColor,
                    selectedTextColor = selectedTextColor,
                    indicatorColor = indicatorColor,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

/** UI-002: én fælles labelstørrelse — den største, hvor ALLE labels passer, ikke én pr. label. */
internal fun sharedNavLabelFontSize(
    labels: List<String>,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    budgetPx: Float,
    measureWidthPx: (String, TextUnit) -> Float
): TextUnit {
    if (labels.isEmpty() || budgetPx <= 0f) return minFontSize
    if (labels.all { measureWidthPx(it, maxFontSize) <= budgetPx }) return maxFontSize
    var candidate = maxFontSize.value
    while (candidate > minFontSize.value) {
        candidate = (candidate - LabelFontStepSp).coerceAtLeast(minFontSize.value)
        val sized = candidate.sp
        if (labels.all { measureWidthPx(it, sized) <= budgetPx }) return sized
    }
    return minFontSize
}

internal const val BottomNavOpaqueAlpha = 0.98f
internal const val BottomNavHazeOverlayAlpha = 0.94f

@Immutable
internal data class IronLogNavColors(
    val containerColor: Color,
    val selectedIconColor: Color,
    val selectedTextColor: Color,
    val indicatorColor: Color
)

@Composable
internal fun rememberIronLogNavColors(): IronLogNavColors {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    return IronLogNavColors(
        containerColor = CardContainer,
        selectedIconColor = if (isDark) MaterialTheme.colorScheme.onPrimaryContainer else navigationBlue,
        selectedTextColor = if (isDark) MaterialTheme.colorScheme.primary else navigationBlue,
        indicatorColor = if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    )
}

/** Bredde uden for labels: M3-barens kant og 8 dp mellem faner plus 2 dp luft på hver side af hver label. */
private val NavLabelSlotBudget = 72.dp
private const val LabelFontStepSp = 0.5f
