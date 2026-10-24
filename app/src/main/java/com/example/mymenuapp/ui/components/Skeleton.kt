package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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

/** Statiske placeholders uden shimmer; bruges kun hvor ventetiden er målt (fx `debounce(300)`). */

private val SkeletonCornerRadius = 8.dp

@Composable
private fun skeletonColor(): Color =
    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)

@Composable
private fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SkeletonCornerRadius)
) {
    Box(
        modifier = modifier.background(color = skeletonColor(), shape = shape)
    )
}

/** Spinner i et tomt område; live region annoncerer ventetiden én gang. */
@Composable
fun LoadingArea(
    modifier: Modifier = Modifier,
    label: String = "Loading"
) {
    Box(
        modifier = modifier.semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = label
        },
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp)
        )
    }
}

/** Øvelsesbibliotekets form under indlæsning; spejler listen så intet springer når data lander. */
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
