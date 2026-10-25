package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.ScreenPadding

/** Statiske placeholders uden shimmer; bruges kun hvor ventetiden er målt (fx `debounce(300)`). */

private val SkeletonHeadingRadius = 8.dp
private val SkeletonLineRadius = 12.dp
private val SkeletonPillRadius = 14.dp

@Composable
private fun Modifier.cardBorder(shape: Shape): Modifier =
    if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) this
    else border(BorderStroke(1.dp, CardHairline), shape)

@Composable
private fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SkeletonLineRadius)
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer, shape)
            .cardBorder(shape)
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

/** Log-sidens form under indlæsning; topbar og datostribe er allerede tegnet. */
@Composable
fun WorkoutPageSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(ScreenPadding)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Loading workout"
            },
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = MaterialTheme.shapes.large
        )
        SkeletonBox(
            modifier = Modifier.size(40.dp),
            shape = CircleShape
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
                        .height(12.dp),
                    shape = RoundedCornerShape(SkeletonHeadingRadius)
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
                            SkeletonBox(
                                modifier = Modifier.fillMaxWidth(0.5f).height(11.dp),
                                shape = RoundedCornerShape(SkeletonPillRadius)
                            )
                        }
                    }
                }
            }
        }
    }
}
