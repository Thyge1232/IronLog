package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.ScreenPadding

private val CardCornerRadius = 14.dp

/** Én række i et grupperet kort: LazyColumn-items med index/count tegner ét sammenhængende kort. */
@Composable
fun GroupedCardItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isFirst = index == 0
    val isLast = index == count - 1
    val corner = CornerSize(CardCornerRadius)
    val none = CornerSize(0.dp)
    val shape = RoundedCornerShape(
        topStart = if (isFirst) corner else none,
        topEnd = if (isFirst) corner else none,
        bottomEnd = if (isLast) corner else none,
        bottomStart = if (isLast) corner else none
    )
    // Skyggens omrids forlænges forbi indre kanter og klippes ved rækkens grænse: én sømfri skygge pr. gruppe.
    val shadowShape = remember(isFirst, isLast) {
        object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                val ext = with(density) { 24.dp.toPx() }
                val r = with(density) { CornerRadius(CardCornerRadius.toPx()) }
                val top = if (isFirst) r else CornerRadius.Zero
                val bottom = if (isLast) r else CornerRadius.Zero
                return Outline.Rounded(RoundRect(
                    0f, if (isFirst) 0f else -ext, size.width, if (isLast) size.height else size.height + ext,
                    top, top, bottom, bottom
                ))
            }
        }
    }
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .padding(bottom = if (isLast) 8.dp else 0.dp)
            .drawWithContent {
                val bleed = 24.dp.toPx()
                clipRect(-bleed, if (isFirst) -bleed else 0f, size.width + bleed, if (isLast) size.height + bleed else size.height) {
                    this@drawWithContent.drawContent()
                }
            }
            .shadow(CardShadowElevation, shadowShape, clip = false)
    ) {
        Column {
            content()
            if (!isLast) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}
