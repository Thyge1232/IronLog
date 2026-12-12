package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.example.mymenuapp.ui.theme.ScreenPadding

/** Højden er fælles for rod og underskærm; kun titelstørrelsen skifter (DS-001). */
private val HeaderMinHeight = 56.dp
private val HeaderBackStartPadding = 8.dp
private val HeaderIconSize = 22.dp

/** Det ene skærmhoved: [compact] er underskærmens 18 sp-titel, ellers fanerodens 32 sp. */
@Composable
fun IronLogScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    subtitle: String? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleStyle: TextStyle =
        if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displayMedium,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HeaderMinHeight)
            .padding(
                start = if (onBack == null) ScreenPadding else HeaderBackStartPadding,
                end = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Lucide.ChevronLeft,
                    contentDescription = "Back",
                    modifier = Modifier.size(HeaderIconSize)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = titleStyle,
                // Kun 500/650/800 findes i Roboto Flex; SemiBold (600) blev afrundet til 650 i stilhed.
                fontWeight = FontWeight(650),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

/** Fanernes rod-header: titlen og Settings-knappen sidder samme sted på alle faner. */
@Composable
fun IronLogRootHeader(
    title: String,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.displayMedium,
    onBack: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    IronLogScreenHeader(
        title = title,
        modifier = modifier,
        titleStyle = titleStyle,
        onBack = onBack
    ) {
        actions()
        if (onOpenSettings != null) {
            SettingsTopBarAction(onClick = onOpenSettings)
        }
    }
}

/** Den ene Settings-indgang: samme ikon, størrelse og contentDescription på alle rodskærme. */
@Composable
internal fun SettingsTopBarAction(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            Lucide.Settings,
            contentDescription = "Settings",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HeaderIconSize)
        )
    }
}
