package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline

internal val NavigationRailMinWidthBreakpoint = 600.dp
internal val MultiPaneMinWidthBreakpoint = 720.dp
internal val SingleColumnMaxWidth = 640.dp
internal val WideListMaxWidth = 840.dp
internal const val IronLogNavigationRailTag = "ironlog-navigation-rail"

@Composable
internal fun rememberWindowWidthDp(): Dp {
    val density = LocalDensity.current
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    val configuration = LocalConfiguration.current
    return with(density) { containerWidthPx.toDp() }
        .takeIf { it > 0.dp }
        ?: configuration.screenWidthDp.dp
}

internal fun shouldUseNavigationRail(
    windowWidthDp: Dp,
    showBottomBar: Boolean
): Boolean = showBottomBar && windowWidthDp >= NavigationRailMinWidthBreakpoint

/** Centers single-column screens on wide tablets/foldables without altering narrow layouts. */
fun Modifier.adaptiveMaxWidth(maxWidth: Dp = SingleColumnMaxWidth): Modifier =
    this
        .fillMaxWidth()
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = maxWidth)
        .fillMaxWidth()

@Composable
internal fun IronLogNavigationRail(
    selectedTab: BottomNavDestination?,
    onTabClick: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val navColors = rememberIronLogNavColors()
    val hairlineColor = CardHairline
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val railModifier = modifier
        .testTag(IronLogNavigationRailTag)
        .drawWithCache {
            val stroke = 1.dp.toPx()
            val x = if (isRtl) stroke / 2f else size.width - stroke / 2f
            val start = Offset(x, 0f)
            val end = Offset(x, size.height)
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
    NavigationRail(
        modifier = railModifier,
        containerColor = navColors.containerColor.copy(alpha = BottomNavOpaqueAlpha),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Spacer(Modifier.weight(1f))
        bottomNavItems.forEach { destination ->
            val isSelected = destination == selectedTab
            NavigationRailItem(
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
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight(650) else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = navColors.selectedIconColor,
                    selectedTextColor = navColors.selectedTextColor,
                    indicatorColor = navColors.indicatorColor,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
        Spacer(Modifier.weight(1f))
    }
}
