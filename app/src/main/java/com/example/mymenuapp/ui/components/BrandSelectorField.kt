package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.SheetPadding

private val BrandMenuMaxHeight = 280.dp
private const val SHEET_THRESHOLD = 7

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrandSelectorField(
    brands: List<String>,
    selectedBrand: String?,
    onBrandSelected: (String?) -> Unit,
    onExpandedChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showSheet by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val density = LocalDensity.current
    val screenHeightPx = with(density) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }
    val menuMaxPx = with(density) { BrandMenuMaxHeight.toPx() }
    var spaceBelowPx by remember { mutableFloatStateOf(Float.MAX_VALUE) }

    fun closeAll() {
        menuExpanded = false
        showSheet = false
        query = ""
        onExpandedChange(false)
    }
    fun requestOpen() {
        // A#2/B#1: anchored menu kun når der er plads; ellers sheet-fallback.
        if (brands.size > SHEET_THRESHOLD || spaceBelowPx < menuMaxPx) {
            showSheet = true
            onExpandedChange(true)
        } else {
            menuExpanded = true
            onExpandedChange(true)
        }
    }

    ExposedDropdownMenuBox(
        expanded = menuExpanded,
        onExpandedChange = { want -> if (want) requestOpen() else closeAll() },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedBrand ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Brand") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
                .onGloballyPositioned { coords ->
                    spaceBelowPx = screenHeightPx - coords.boundsInWindow().bottom
                }
        )
        ExposedDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { closeAll() },
            modifier = Modifier.heightIn(max = BrandMenuMaxHeight)
        ) {
            // A#1: engelsk streng. A#3/B#5: ikon + neutral farve (se anbefaling).
            DropdownMenuItem(
                text = {
                    Text(
                        "None (remove brand)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = { onBrandSelected(null); closeAll() }
            )
            HorizontalDivider()
            brands.forEach { brand ->
                DropdownMenuItem(
                    text = { Text(brand, color = MaterialTheme.colorScheme.onSurface) },
                    trailingIcon = if (brand == selectedBrand) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = { onBrandSelected(brand); closeAll() }
                )
            }
            // A#4: 12dp indre bund-padding, sidste item altid fuldt synligt.
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { closeAll() }) {
            Column(Modifier.padding(horizontal = SheetPadding).padding(bottom = 24.dp)) {
                Text(
                    "Brand",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search brands...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
                LazyColumn(modifier = Modifier.heightIn(max = BrandMenuMaxHeight)) {
                    item {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "None (remove brand)",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { onBrandSelected(null); closeAll() }
                        )
                    }
                    items(brands.filter { it.contains(query, ignoreCase = true) }) { brand ->
                        DropdownMenuItem(
                            text = { Text(brand) },
                            onClick = { onBrandSelected(brand); closeAll() }
                        )
                    }
                }
            }
        }
    }
}

// B#2: scrim-overlay til screen-root; placeres EFTER content, FØR popup-lag.
@Composable
internal fun MenuScrimOverlay(visible: Boolean, onDismiss: () -> Unit) {
    if (visible) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )
    }
}