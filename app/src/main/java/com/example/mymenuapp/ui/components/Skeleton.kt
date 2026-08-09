package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ScreenPadding

/**
 * Placeholder shapes shown while content loads.
 *
 * There is no shimmer. An animation would run a recomposition loop for its own sake, and the point
 * of a skeleton is that the layout stops moving — adding a travelling highlight puts motion back
 * into the one moment the screen is meant to be still. A static block already says "something goes
 * here, it is on its way".
 *
 * Use these only where a wait has been *measured*. A skeleton that appears for 30ms is a flicker,
 * and worse than the blank it replaces. The exercise library qualifies: its search pipeline runs
 * through `debounce(300)`, which delays even the first emission, so the list is provably empty for
 * at least three tenths of a second on every open.
 */

private val SkeletonCornerRadius = 8.dp

@Composable
private fun skeletonColor(): Color =
    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SkeletonCornerRadius)
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.background(color = skeletonColor(), shape = shape)
    )
}

/**
 * A stack of lines. The last one is short, because that is what a last line of text looks like and
 * a column of identical full-width bars reads as a table rather than as prose.
 */
@Composable
fun SkeletonText(
    modifier: Modifier = Modifier,
    lines: Int = 1,
    lineHeight: Dp = 14.dp,
    spacing: Dp = 6.dp
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        repeat(lines) { index ->
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(if (index == lines - 1 && lines > 1) 0.7f else 1f)
                    .height(lineHeight)
            )
        }
    }
}

/**
 * The exercise library's shape while it loads: a group heading, then rows of a title over a
 * subtitle. Mirrors the real list closely enough that nothing jumps when the data lands.
 *
 * Carries a polite live region rather than a per-row description, so a screen reader announces the
 * wait once instead of reading out a dozen identical placeholders.
 */
@Composable
fun ExerciseListSkeleton(
    modifier: Modifier = Modifier,
    groups: Int = 3,
    rowsPerGroup: Int = 4
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Loading exercises"
            },
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        repeat(groups) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SkeletonBox(
                    modifier = Modifier
                        .padding(horizontal = ScreenPadding)
                        .width(96.dp)
                        .height(12.dp)
                )
                repeat(rowsPerGroup) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(0.6f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SkeletonBox(modifier = Modifier.fillMaxWidth().height(15.dp))
                            SkeletonBox(modifier = Modifier.fillMaxWidth(0.5f).height(11.dp))
                        }
                    }
                }
            }
        }
    }
}
