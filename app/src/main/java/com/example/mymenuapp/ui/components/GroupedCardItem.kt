package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ScreenPadding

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
    val large = MaterialTheme.shapes.large
    val none = CornerSize(0.dp)
    val shape = RoundedCornerShape(
        topStart = if (isFirst) large.topStart else none,
        topEnd = if (isFirst) large.topEnd else none,
        bottomEnd = if (isLast) large.bottomEnd else none,
        bottomStart = if (isLast) large.bottomStart else none
    )
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .padding(bottom = if (isLast) 8.dp else 0.dp)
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
