package com.example.ironlog.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.ironlog.ui.theme.LocalIsDarkTheme
import com.example.ironlog.ui.theme.MenuBorder
import com.example.ironlog.ui.theme.SheetSectionShape

// Raised surface in dark, border + shadow in light.
@Composable
internal fun IronLogOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    header: String? = null,
    onHeaderClick: (() -> Unit)? = null,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = SheetSectionShape,
        containerColor = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MenuDefaults.containerColor
        },
        border = if (isDark) null else MenuBorder
    ) {
        if (header != null) {
            RowMenuHeader(header, onClick = onHeaderClick)
            HorizontalDivider()
        }
        content()
    }
}
