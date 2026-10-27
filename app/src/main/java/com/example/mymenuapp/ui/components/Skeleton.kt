package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CollapsedExerciseCardHeight
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetRowHeight

private val SkeletonHeadingRadius = 8.dp
private val SkeletonLineRadius = 12.dp
private val SkeletonPillRadius = 14.dp
private val SkeletonTitleHeight = 24.dp
private val SkeletonMetaHeight = 12.dp
private val SkeletonChipWidth = 72.dp
private val SkeletonChipHeight = 28.dp
private val SkeletonRowTitleHeight = 16.dp
private val SkeletonKpiHeight = 92.dp
private val SkeletonSparklineWidth = 72.dp
private val SkeletonSparklineHeight = 32.dp
private val SkeletonRecordRowHeight = 48.dp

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
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape)
            .cardBorder(shape)
    )
}

@Composable
private fun SkeletonCard(
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
            .cardBorder(MaterialTheme.shapes.large)
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** Spinner i et tomt område; kun til korte, lokale ventetider. */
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

/** Programlistens kort under indlæsning; samme blokke som ProgramCard. */
@Composable
fun ProgramListSkeleton(
    modifier: Modifier = Modifier,
    cards: Int = 3
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 8.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Loading programs"
            },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(cards) {
            SkeletonCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.72f).height(SkeletonTitleHeight),
                            shape = RoundedCornerShape(SkeletonHeadingRadius)
                        )
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.48f).height(SkeletonMetaHeight),
                            shape = RoundedCornerShape(SkeletonPillRadius)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    SkeletonBox(
                        modifier = Modifier.width(56.dp).height(SkeletonChipHeight),
                        shape = RoundedCornerShape(SkeletonPillRadius)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) {
                        SkeletonBox(
                            modifier = Modifier.width(SkeletonChipWidth).height(SkeletonChipHeight),
                            shape = RoundedCornerShape(SkeletonPillRadius)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBox(
                        modifier = Modifier.weight(1f).height(SecondaryActionHeight),
                        shape = RoundedCornerShape(SkeletonPillRadius)
                    )
                    SkeletonBox(
                        modifier = Modifier.weight(1f).height(SecondaryActionHeight),
                        shape = RoundedCornerShape(SkeletonPillRadius)
                    )
                    SkeletonBox(
                        modifier = Modifier.width(SkeletonChipWidth).height(SecondaryActionHeight),
                        shape = RoundedCornerShape(SkeletonPillRadius)
                    )
                }
            }
        }
    }
}

/** Øvelsesbibliotekets rækker under indlæsning; samme grupper og rækkehøjde som listen. */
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            .height(SetRowHeight)
                            .padding(horizontal = ScreenPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SkeletonBox(
                                modifier = Modifier.fillMaxWidth(0.6f).height(SkeletonRowTitleHeight)
                            )
                            SkeletonBox(
                                modifier = Modifier.fillMaxWidth(0.3f).height(SkeletonMetaHeight),
                                shape = RoundedCornerShape(SkeletonPillRadius)
                            )
                        }
                        SkeletonBox(
                            modifier = Modifier.size(SecondaryActionHeight),
                            shape = CircleShape
                        )
                    }
                }
            }
        }
    }
}

/** Træningssidens form under indlæsning; samme sammenklappede øvelseskort som listen. */
@Composable
fun WorkoutPageSkeleton(
    modifier: Modifier = Modifier,
    exercises: Int = 5
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Loading workout"
            },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(exercises) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CollapsedExerciseCardHeight)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.shapes.large
                    )
                    .cardBorder(MaterialTheme.shapes.large)
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth(0.55f).height(SkeletonRowTitleHeight)
                )
            }
        }
    }
}

/** Progress-sidens kort og rækker under indlæsning. */
@Composable
fun ProgressSkeleton(
    modifier: Modifier = Modifier,
    keyLiftRows: Int = 3,
    recordRows: Int = 2
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Loading progress"
            },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) {
                SkeletonBox(
                    modifier = Modifier.weight(1f).height(SecondaryActionHeight),
                    shape = RoundedCornerShape(SkeletonPillRadius)
                )
            }
        }
        SkeletonCard(verticalPadding = 16.dp) {
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.4f).height(SkeletonRowTitleHeight),
                shape = RoundedCornerShape(SkeletonHeadingRadius)
            )
            repeat(keyLiftRows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SetRowHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.6f).height(SkeletonRowTitleHeight)
                        )
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.4f).height(SkeletonMetaHeight),
                            shape = RoundedCornerShape(SkeletonPillRadius)
                        )
                    }
                    SkeletonBox(
                        modifier = Modifier
                            .width(SkeletonSparklineWidth)
                            .height(SkeletonSparklineHeight)
                    )
                }
            }
        }
        SkeletonCard(verticalPadding = 16.dp) {
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.35f).height(SkeletonRowTitleHeight),
                shape = RoundedCornerShape(SkeletonHeadingRadius)
            )
            repeat(recordRows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SkeletonRecordRowHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(
                        modifier = Modifier.size(SkeletonChipHeight),
                        shape = CircleShape
                    )
                    SkeletonBox(modifier = Modifier.weight(1f).height(SkeletonRowTitleHeight))
                    SkeletonBox(
                        modifier = Modifier.width(56.dp).height(SkeletonRowTitleHeight)
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                SkeletonBox(
                    modifier = Modifier.weight(1f).height(SkeletonKpiHeight),
                    shape = MaterialTheme.shapes.medium
                )
            }
        }
        SkeletonBox(
            modifier = Modifier.fillMaxWidth().height(SecondaryActionHeight),
            shape = RoundedCornerShape(SkeletonPillRadius)
        )
    }
}
