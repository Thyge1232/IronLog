package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.groupedVerticalCardShape

/** Én række i et grupperet kort: LazyColumn-items med index/count tegner ét sammenhængende kort. */
@Composable
fun GroupedCardItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLast = index == count - 1
    val shape = groupedVerticalCardShape(index, count)
    val border = CardDefaultBorder
    Box(
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .padding(bottom = if (isLast) 8.dp else 0.dp)
    ) {
        Surface(
            shape = shape,
            color = CardContainer,
            border = border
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
}
