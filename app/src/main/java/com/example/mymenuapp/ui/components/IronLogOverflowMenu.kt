package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.MenuBorder

// Kant i mørkt (MenuBorder), M3-skygge i lyst. Se docs/komponenter/handoffs/menuer-handoff.md MN-01.
@Composable
internal fun IronLogOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    header: String? = null,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        border = MenuBorder
    ) {
        if (header != null) {
            RowMenuHeader(header)
            HorizontalDivider()
        }
        content()
    }
}
