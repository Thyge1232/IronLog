package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/** Underskærmens hoved: [IronLogScreenHeader] kompakt på `surface`; kaldesteder bygger ikke egen top-bar. */
@Composable
fun CompactIndustrialTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        IronLogScreenHeader(
            title = title,
            compact = true,
            subtitle = subtitle,
            subtitleColor = subtitleColor,
            titleStyle = titleStyle,
            onBack = onBack,
            actions = actions
        )
    }
}
