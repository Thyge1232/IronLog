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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.screens.training.volume.ledgerTileShape
import com.example.mymenuapp.ui.theme.CardBorder
import com.example.mymenuapp.ui.theme.CardCornerRadius
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.CollapsedExerciseCardHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetCellShape
import com.example.mymenuapp.ui.theme.SetRowHeight

private val SkeletonHeadingRadius = 8.dp
private val SkeletonLineRadius = 12.dp
private val SkeletonPillRadius = 14.dp
private val SkeletonTitleHeight = 24.dp
private val SkeletonMetaHeight = 12.dp
private val SkeletonChipHeight = 28.dp
private val SkeletonRowTitleHeight = 16.dp
private val SkeletonKpiHeight = 92.dp
private val SkeletonSparklineWidth = 72.dp
private val SkeletonSparklineHeight = 32.dp
private val SkeletonRecordRowHeight = 48.dp

@Composable
private fun Modifier.cardBorder(shape: Shape): Modifier =
    border(BorderStroke(1.dp, CardBorder), shape)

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
    shape: Shape = RoundedCornerShape(CardCornerRadius),
    verticalPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, shape)
            .cardBorder(shape)
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** Spinner i et tomt område; labelen står som synlig tekst, ikke kun i semantics (K-B2-2). */
@Composable
fun LoadingArea(
    modifier: Modifier = Modifier,
    label: String = "Loading"
) {
    Column(
        modifier = modifier.semantics {
            liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Programlistens kort under indlæsning; samme blokke som ProgramCard. */
@Composable
fun ProgramListSkeleton(
    modifier: Modifier = Modifier,
    cards: Int = 2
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
                Row(verticalAlignment = Alignment.Top) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBox(
                        modifier = Modifier.width(108.dp).height(SecondaryActionHeight),
                        shape = PillShape
                    )
                    SkeletonBox(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape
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

/** Træningssidens form under indlæsning: 1 udvidet øvelseskort + kompakte kollapsede kort under (UX-25). */
@Composable
fun WorkoutPageSkeleton(
    modifier: Modifier = Modifier,
    exercises: Int = 4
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
        if (exercises > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.shapes.large
                    )
                    .cardBorder(MaterialTheme.shapes.large)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.55f).height(SkeletonTitleHeight),
                        shape = RoundedCornerShape(SkeletonHeadingRadius)
                    )
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.45f).height(SkeletonMetaHeight),
                        shape = RoundedCornerShape(SkeletonPillRadius)
                    )
                }
                repeat(2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SetRowHeight),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBox(
                            modifier = Modifier.width(56.dp).height(SkeletonRowTitleHeight),
                            shape = RoundedCornerShape(SkeletonPillRadius)
                        )
                        SkeletonBox(
                            modifier = Modifier.weight(1.15f).height(SecondaryActionHeight),
                            shape = SetCellShape
                        )
                        SkeletonBox(
                            modifier = Modifier.weight(0.925f).height(SecondaryActionHeight),
                            shape = SetCellShape
                        )
                        SkeletonBox(
                            modifier = Modifier.weight(0.925f).height(SecondaryActionHeight),
                            shape = SetCellShape
                        )
                        SkeletonBox(
                            modifier = Modifier.size(SecondaryActionHeight),
                            shape = CircleShape
                        )
                    }
                }
            }
        }
        repeat((exercises - 1).coerceAtLeast(0)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CollapsedExerciseCardHeight)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.shapes.large
                    )
                    .cardBorder(MaterialTheme.shapes.large)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.55f).height(SkeletonRowTitleHeight)
                    )
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth(0.35f).height(SkeletonMetaHeight),
                        shape = RoundedCornerShape(SkeletonPillRadius)
                    )
                }
                SkeletonBox(
                    modifier = Modifier.width(36.dp).height(24.dp),
                    shape = MaterialTheme.shapes.small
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
                    shape = PillShape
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
                    shape = RoundedCornerShape(CardCornerRadius)
                )
            }
        }
        SkeletonBox(
            modifier = Modifier.fillMaxWidth().height(SecondaryActionHeight),
            shape = RoundedCornerShape(SkeletonPillRadius)
        )
    }
}

/** Cyklussens søjler i skeletet: samme relative højder som `barHeightFor`. */
private val CockpitSkeletonBarFractions: List<Float> = run {
    val max = CyclePlan.cycle.maxOf { it.multiplier }
    CyclePlan.cycle.map { 0.70f * it.multiplier / max }
}

/** Cockpittets cykluskort, ledger-rækker og indstillinger under indlæsning (DS-018). */
@Composable
fun VolumeCockpitSkeleton(
    modifier: Modifier = Modifier,
    ledgerRows: Int = 4
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Loading volume…",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        SkeletonCard(verticalPadding = 16.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.6f).height(SkeletonMetaHeight),
                            shape = RoundedCornerShape(SkeletonHeadingRadius)
                        )
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.45f).height(SkeletonTitleHeight)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                CockpitSkeletonBarFractions.forEach { fraction ->
                    SkeletonBox(
                        modifier = Modifier.weight(1f).fillMaxHeight(fraction),
                        shape = RoundedCornerShape(2.dp)
                    )
                }
            }
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.55f).height(SkeletonMetaHeight)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SkeletonBox(
                modifier = Modifier.width(120.dp).height(SkeletonRowTitleHeight),
                shape = RoundedCornerShape(SkeletonHeadingRadius)
            )
            repeat(ledgerRows) { index ->
                val shape = ledgerTileShape(
                    isFirst = index == 0,
                    isLast = index == ledgerRows - 1
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer, shape)
                        .cardBorder(shape)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeletonBox(
                            modifier = Modifier.fillMaxWidth(0.4f).height(SkeletonRowTitleHeight)
                        )
                        Spacer(Modifier.weight(1f))
                        SkeletonBox(modifier = Modifier.width(48.dp).height(SkeletonRowTitleHeight))
                    }
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        shape = RoundedCornerShape(4.dp)
                    )
                    SkeletonBox(modifier = Modifier.width(88.dp).height(SkeletonMetaHeight))
                }
            }
        }
        SkeletonCard(verticalPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(
                    modifier = Modifier.size(20.dp),
                    shape = RoundedCornerShape(4.dp)
                )
                Spacer(Modifier.width(12.dp))
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth(0.4f).height(SkeletonRowTitleHeight)
                )
                Spacer(Modifier.weight(1f))
                SkeletonBox(
                    modifier = Modifier.width(112.dp).height(40.dp),
                    shape = PillShape
                )
            }
            SkeletonBox(modifier = Modifier.fillMaxWidth().height(1.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(
                    modifier = Modifier.size(20.dp),
                    shape = RoundedCornerShape(4.dp)
                )
                Spacer(Modifier.width(12.dp))
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth(0.3f).height(SkeletonRowTitleHeight)
                )
                Spacer(Modifier.weight(1f))
                SkeletonBox(modifier = Modifier.width(72.dp).height(SkeletonRowTitleHeight))
            }
        }
    }
}
